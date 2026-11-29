package com.assurcy2000.service;

import com.assurcy2000.dao.ContractDao;
import com.assurcy2000.dao.GuaranteeDao;
import com.assurcy2000.dao.InsuranceTypeDao;
import com.assurcy2000.dao.PaymentDao;
import com.assurcy2000.dao.UserDao;
import com.assurcy2000.dto.request.CreateContractRequest;
import com.assurcy2000.model.Guarantee;
import com.assurcy2000.model.InsuranceType;
import com.assurcy2000.model.User;
import com.assurcy2000.dto.request.ContractSearchRequest;
import com.assurcy2000.model.Contract;
import com.assurcy2000.model.enums.ContractStatus;
import com.assurcy2000.persistence.HibernateTransactionRunner;
import com.assurcy2000.persistence.TransactionRunner;
import com.assurcy2000.security.Policy;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.service.exceptions.NotFoundException;
import com.assurcy2000.service.exceptions.ValidationException;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.assurcy2000.security.Permission.*;
/**
 * Contrats : création, modification, consultation et actions de statut (activer, suspendre,
 * résilier, renouveler), ainsi que l'expiration automatique.
 * <p>
 * Les échéances de paiement suivent le contrat ({@link PaymentSchedule}), dans la même transaction.
 * Un client ne voit que ses contrats ; un contrat qu'il ne peut pas lire est « introuvable » (404).
 */
public class ContractService {

    /** Numéros de contrat : CTR-<année>-<compteur sur 4 chiffres>, ex. CTR-2026-0001 (voir ReferenceNumbers). */
    static final String NUMBER_PREFIX = "CTR-";
    /**
     * Largeur du compteur des numéros de contrat.
     */
    static final int NUMBER_DIGITS = 4;

    private final ContractDao contractDao;
    private final UserDao userDao;
    private final InsuranceTypeDao insuranceTypeDao;
    private final GuaranteeDao guaranteeDao;
    private final PaymentSchedule schedule;
    private final TransactionRunner tx;

    /**
     * Crée le service avec ses DAO, l'échéancier et des transactions Hibernate.
     */
    public ContractService() {
        this(new ContractDao(), new UserDao(), new InsuranceTypeDao(), new GuaranteeDao(),
                new PaymentSchedule(new PaymentDao()), new HibernateTransactionRunner());
    }

    /**
     * Constructeur avec dépendances injectées (utilisé par les tests).
     *
     * @param contractDao      DAO des contrats
     * @param userDao          DAO des utilisateurs
     * @param insuranceTypeDao DAO des types d'assurance
     * @param guaranteeDao     DAO des garanties
     * @param schedule         échéancier des paiements
     * @param tx               exécute le code dans une transaction
     */
    public ContractService(ContractDao contractDao, UserDao userDao, InsuranceTypeDao insuranceTypeDao,
                           GuaranteeDao guaranteeDao, PaymentSchedule schedule, TransactionRunner tx) {
        this.contractDao = contractDao;
        this.userDao = userDao;
        this.insuranceTypeDao = insuranceTypeDao;
        this.guaranteeDao = guaranteeDao;
        this.schedule = schedule;
        this.tx = tx;
    }

    /**
     * Crée un contrat EN_ATTENTE pour un client. Le format des champs a déjà été vérifié par la servlet ;
     * ici on vérifie ce qui demande la base : client, type actif, garanties proposées par ce type.
     * Prime vide = prix de base du type. L'agent connecté devient le gestionnaire du contrat.
     * Les échéances mensuelles sont créées dans la même transaction (PaymentSchedule).
     * <p>
     * Droit requis : {@code CONTRACT_WRITE}.
     *
     * @param actor agent connecté
     * @param req   formulaire de contrat, déjà vérifié par la servlet
     * @return le contrat créé
     * @throws ValidationException si le client n'existe pas, si le type est inconnu ou désactivé, ou si une garantie
     *         n'est pas proposée par le type
     */
    public Contract create(SessionUser actor, CreateContractRequest req) {
        Policy.require(actor, CONTRACT_WRITE);
        return tx.inTransaction(() -> {
            User client = findClient(req.clientId());
            InsuranceType type = findActiveType(req.insuranceTypeId());
            Set<Guarantee> guarantees = guaranteesOfType(type, req.guaranteeIds());

            Contract contract = new Contract(nextNumber(), req.startDate(), req.endDate(),
                    req.premium() != null ? req.premium() : type.getBasePrice(), client, type);
            contract.setStatus(ContractStatus.EN_ATTENTE);
            contract.setAgent(userDao.getReference(actor.id()));
            contract.setGuarantees(guarantees);
            Contract saved = contractDao.save(contract);
            schedule.generate(saved);
            return saved;
        });
    }

    /**
     * Modifie un contrat (même formulaire que la création).
     * <ul>
     *   <li>Dates, prime et garanties : toujours modifiables (sauf contrat résilié ou expiré).</li>
     *   <li>Client et type d'assurance : seulement tant que le contrat est {@code EN_ATTENTE}.</li>
     *   <li>Statut : jamais ici, uniquement par les actions (activer, suspendre, résilier, renouveler).</li>
     *   <li>Numéro : jamais.</li>
     * </ul>
     * Prime vide = prime actuelle conservée.
     * L'échéancier suit les nouvelles dates et la nouvelle prime (échéances payées inchangées).
     * <p>
     * Droit requis : {@code CONTRACT_WRITE}.
     *
     * @param actor agent connecté
     * @param id    identifiant du contrat
     * @param req   formulaire de contrat
     * @return le contrat modifié
     * @throws NotFoundException si le contrat n'existe pas
     * @throws ValidationException si le contrat est résilié ou expiré, si le client ou le type change alors qu'il
     *         n'est plus en attente, ou si une garantie n'est pas proposée par le type
     */
    public Contract update(SessionUser actor, Long id, CreateContractRequest req) {
        Policy.require(actor, CONTRACT_WRITE);
        return tx.inTransaction(() -> {
            Contract contract = contractDao.findById(id)
                    .orElseThrow(() -> new NotFoundException("Contrat introuvable."));

            if (!contract.getStatus().isInForce()) {
                throw new ValidationException(Map.of("status",
                        "Un contrat " + contract.getStatus().getLabel().toLowerCase() + " ne peut plus être modifié."));
            }

            boolean clientChanged = !contract.getClient().getId().equals(req.clientId());
            boolean typeChanged = !contract.getInsuranceType().getId().equals(req.insuranceTypeId());
            if (contract.getStatus() != ContractStatus.EN_ATTENTE && (clientChanged || typeChanged)) {
                Map<String, String> errors = new LinkedHashMap<>();
                String msg = "Modifiable seulement tant que le contrat est en attente.";
                if (clientChanged) errors.put("clientId", msg);
                if (typeChanged) errors.put("insuranceTypeId", msg);
                throw new ValidationException(errors);
            }
            if (clientChanged) contract.setClient(findClient(req.clientId()));
            if (typeChanged) contract.setInsuranceType(findActiveType(req.insuranceTypeId()));

            contract.setGuarantees(guaranteesOfType(contract.getInsuranceType(), req.guaranteeIds()));
            contract.setStartDate(req.startDate());
            contract.setEndDate(req.endDate());
            if (req.premium() != null) contract.setPremium(req.premium());
            Contract updated = contractDao.update(contract);
            schedule.resync(updated);
            return updated;
        });
    }

    /**
     * @param clientId identifiant du client
     * @return le client
     * @throws ValidationException si l'utilisateur n'existe pas ou n'est pas un client
     */
    private User findClient(Long clientId) {
        return userDao.findById(clientId)
                .filter(User::isClient)
                .orElseThrow(() -> new ValidationException(Map.of("clientId", "Client introuvable.")));
    }

    /**
     * @param typeId identifiant du type d'assurance
     * @return le type, avec ses garanties
     * @throws ValidationException si le type n'existe pas ou est désactivé
     */
    private InsuranceType findActiveType(Long typeId) {
        return insuranceTypeDao.findById(typeId)
                .filter(InsuranceType::isActive)
                .orElseThrow(() -> new ValidationException(Map.of("insuranceTypeId", "Type d'assurance introuvable ou désactivé.")));
    }

    /**
     * Les garanties choisies, à condition qu'elles soient toutes proposées par le type (sinon erreur sur le formulaire).
     *
     * @param type         type d'assurance du contrat
     * @param guaranteeIds garanties choisies
     * @return les garanties choisies
     * @throws ValidationException si une garantie n'est pas proposée par le type
     */
    private Set<Guarantee> guaranteesOfType(InsuranceType type, Set<Long> guaranteeIds) {
        Set<Guarantee> guarantees = offeredBy(type, guaranteeIds);
        if (guarantees.size() != guaranteeIds.size()) {
            throw new ValidationException(Map.of("guaranteeIds",
                    "Certaines garanties choisies ne sont pas proposées pour « " + type.getName() + " »."));
        }
        return guarantees;
    }

    /**
     * Parmi les garanties guaranteeIds, celles que le type propose (les autres sont ignorées).
     *
     * @param type         type d'assurance
     * @param guaranteeIds garanties souhaitées
     * @return les garanties souhaitées que le type propose
     */
    private Set<Guarantee> offeredBy(InsuranceType type, Set<Long> guaranteeIds) {
        Set<Guarantee> guarantees = new HashSet<>();
        for (Guarantee g : guaranteeDao.findByInsuranceType(type.getId())) {
            if (guaranteeIds.contains(g.getId())) guarantees.add(g);
        }
        return guarantees;
    }

    /**
     * Numéro suivant de l'année en cours, ex. CTR-2026-0001.
     *
     * @return le prochain numéro de contrat
     */
    private String nextNumber() {
        return ReferenceNumbers.next(NUMBER_PREFIX, NUMBER_DIGITS, contractDao::findMaxNumberWithPrefix);
    }

    /**
     * Contrats visibles par l'utilisateur : un client ne lit que les siens, l'agent et l'admin
     * lisent ceux de tous les clients.
     *
     * @param actor utilisateur connecté
     * @return les contrats, du plus récent au plus ancien
     */
    public List<Contract> listFor(SessionUser actor) {
        if (Policy.readsAll(actor, CONTRACT_READ_ALL, CONTRACT_READ_OWN)) return tx.inTransaction(contractDao::findAll);
        return tx.inTransaction(() -> contractDao.findByClient(actor.id()));
    }

    /**
     * Page « Mes garanties » : les contrats en cours du client connecté, avec leurs garanties.
     * <p>
     * Droit requis : {@code CONTRACT_READ_OWN}.
     *
     * @param actor client connecté
     * @return les contrats en cours (actifs, suspendus, en attente)
     */
    public List<Contract> listOwnWithGuarantees(SessionUser actor) {
        Policy.require(actor, CONTRACT_READ_OWN);
        return tx.inTransaction(() -> contractDao.findByClientWithGuarantees(actor.id(), ContractStatus.IN_FORCE));
    }

    /**
     * Contrats actifs du client connecté : ceux sur lesquels il peut déclarer un sinistre.
     * <p>
     * Droit requis : {@code CONTRACT_READ_OWN}.
     *
     * @param actor client connecté
     * @return les contrats actifs du client
     */
    public List<Contract> listOwnActive(SessionUser actor) {
        Policy.require(actor, CONTRACT_READ_OWN);
        return tx.inTransaction(() -> contractDao.findByClient(actor.id()).stream()
                .filter(c -> c.getStatus() == ContractStatus.ACTIF)
                .toList());
    }

    /**
     * Un contrat, si l'utilisateur a le droit de le lire : un client ne lit que les siens et ne peut
     * pas trouver le contrat d'un autre client à partir de son id.
     *
     * @param actor utilisateur connecté
     * @param id    identifiant du contrat
     * @return le contrat, avec ses garanties et le contrat qu'il renouvelle
     * @throws NotFoundException si le contrat n'existe pas ou si l'utilisateur ne peut pas le lire
     */
    public Contract get(SessionUser actor, Long id) {
        return tx.inTransaction(() -> contractDao.findById(id)
                .filter(c -> Policy.canRead(actor, CONTRACT_READ_ALL, CONTRACT_READ_OWN, c.getClient().getId()))
                .orElseThrow(() -> new NotFoundException("Contrat introuvable.")));
    }

    /**
     * Contrat issu du renouvellement de celui-ci, s'il existe (même règle d'accès que get).
     *
     * @param actor utilisateur connecté
     * @param id    identifiant du contrat renouvelé
     * @return le contrat de renouvellement, ou {@link Optional#empty()} s'il n'y en a pas
     * @throws NotFoundException si le contrat n'existe pas ou si l'utilisateur ne peut pas le lire
     */
    public Optional<Contract> findRenewal(SessionUser actor, Long id) {
        return tx.inTransaction(() -> {
            Contract contract = get(actor, id);
            return contractDao.findRenewalOf(contract.getId());
        });
    }

    /**
     * Recherche réservée aux agents et à l'admin (tous les contrats).
     * <p>
     * Droit requis : {@code CONTRACT_READ_ALL}.
     *
     * @param actor agent ou administrateur connecté
     * @param criteria critères de recherche
     * @return les contrats trouvés
     */
    public List<Contract> search(SessionUser actor, ContractSearchRequest criteria) {
        Policy.require(actor, CONTRACT_READ_ALL);
        return tx.inTransaction(() -> contractDao.search(criteria));
    }

    /* ------------------------------------------------------------------
     * Actions de statut (boutons de la liste des contrats)
     *   EN_ATTENTE ─activer─▶ ACTIF ─suspendre─▶ SUSPENDU ─activer─▶ ACTIF
     *   EN_ATTENTE / ACTIF / SUSPENDU ─résilier─▶ RESILIE (définitif)
     *   ACTIF / EXPIRE ─renouveler─▶ nouveau contrat EN_ATTENTE lié à l'ancien
     * ------------------------------------------------------------------ */

    /**
     * Active un contrat en attente ou suspendu, à condition que sa période ne soit pas terminée.
     * <p>
     * Droit requis : {@code CONTRACT_WRITE}.
     *
     * @param actor agent connecté
     * @param id    identifiant du contrat
     * @return le contrat activé
     * @throws ValidationException si le contrat n'est ni en attente ni suspendu, ou si sa période est terminée
     * @throws NotFoundException si le contrat n'existe pas
     */
    public Contract activate(SessionUser actor, Long id) {
        Policy.require(actor, CONTRACT_WRITE);
        return tx.inTransaction(() -> {
            Contract contract = get(actor, id);
            if (!contract.getStatus().isActivatable()) {
                throw new ValidationException(Map.of("status", "Seul un contrat en attente ou suspendu peut être activé."));
            }
            if (contract.getEndDate().isBefore(LocalDate.now())) {
                throw new ValidationException(Map.of("status",
                        "La période de ce contrat est terminée : renouvelez-le plutôt que de l'activer."));
            }
            contract.setStatus(ContractStatus.ACTIF);
            return contractDao.update(contract);
        });
    }

    /**
     * Résilie un contrat (définitif). La date doit être dans la période du contrat
     * (contrainte chk_contrat_date_resil) et le motif est obligatoire.
     * Les échéances non payées après la date de résiliation sont annulées.
     * <p>
     * Droit requis : {@code CONTRACT_WRITE}.
     *
     * @param actor agent connecté
     * @param id     identifiant du contrat
     * @param date   date de résiliation
     * @param reason motif de résiliation
     * @return le contrat résilié
     * @throws ValidationException si le contrat est déjà résilié ou expiré, ou si la date est hors de sa période
     * @throws NotFoundException si le contrat n'existe pas
     */
    public Contract terminate(SessionUser actor, Long id, LocalDate date, String reason) {
        Policy.require(actor, CONTRACT_WRITE);
        return tx.inTransaction(() -> {
            Contract contract = get(actor, id);
            if (!contract.getStatus().isInForce()) {
                throw new ValidationException(Map.of("status", "Ce contrat est déjà résilié ou expiré."));
            }
            if (date.isBefore(contract.getStartDate()) || date.isAfter(contract.getEndDate())) {
                throw new ValidationException(Map.of("terminationDate",
                        "La date de résiliation doit être comprise dans la période du contrat."));
            }
            contract.setStatus(ContractStatus.RESILIE);
            contract.setTerminationDate(date);
            contract.setTerminationReason(reason);
            schedule.cancelAfter(contract, date);
            return contractDao.update(contract);
        });
    }

    /**
     * Renouvelle un contrat actif ou expiré : nouveau contrat EN_ATTENTE pour la période suivante
     * (début = lendemain de la fin, durée 1 an), même client, type, prime et garanties encore proposées.
     * Un contrat ne se renouvelle qu'une fois. Les échéances du nouveau contrat sont créées.
     * <p>
     * Droit requis : {@code CONTRACT_WRITE}.
     *
     * @param actor agent connecté
     * @param id    identifiant du contrat à renouveler
     * @return le nouveau contrat (en attente)
     * @throws ValidationException si le contrat n'est ni actif ni expiré, s'il a déjà été renouvelé, ou si son type
     *         n'est plus proposé
     * @throws NotFoundException si le contrat n'existe pas
     */
    public Contract renew(SessionUser actor, Long id) {
        Policy.require(actor, CONTRACT_WRITE);
        return tx.inTransaction(() -> {
            Contract previous = get(actor, id);
            if (!previous.getStatus().isRenewable()) {
                throw new ValidationException(Map.of("status", "Seul un contrat actif ou expiré peut être renouvelé."));
            }
            contractDao.findRenewalOf(previous.getId()).ifPresent(r -> {
                throw new ValidationException(Map.of("status",
                        "Ce contrat a déjà été renouvelé (" + r.getNumber() + ")."));
            });
            InsuranceType type = previous.getInsuranceType();
            if (!type.isActive()) {
                throw new ValidationException(Map.of("status",
                        "Le type « " + type.getName() + " » n'est plus proposé : créez un nouveau contrat."));
            }

            // Garanties de l'ancien contrat encore proposées par le type
            Set<Long> previousIds = previous.getGuarantees().stream().map(Guarantee::getId).collect(Collectors.toSet());
            Set<Guarantee> guarantees = offeredBy(type, previousIds);

            LocalDate start = previous.getEndDate().plusDays(1);
            Contract renewal = new Contract(nextNumber(), start, start.plusYears(1).minusDays(1),
                    previous.getPremium(), previous.getClient(), type);
            renewal.setStatus(ContractStatus.EN_ATTENTE);
            renewal.setAgent(userDao.getReference(actor.id()));
            renewal.setPreviousContract(previous);
            renewal.setGuarantees(guarantees);
            Contract saved = contractDao.save(renewal);
            schedule.generate(saved);
            return saved;
        });
    }

    /**
     * Tâche système (ContractExpirationListener) : les contrats actifs ou suspendus dont la date de fin
     * est passée deviennent EXPIRE. Pas d'utilisateur connecté, donc pas de vérification de droits.
     * @return nombre de contrats expirés
     */
    public int expireEndedContracts() {
        return tx.inTransaction(() -> contractDao.expireEndedBefore(LocalDate.now()));
    }

    /**
     * Suspend un contrat actif.
     * <p>
     * Droit requis : {@code CONTRACT_WRITE}.
     *
     * @param actor agent connecté
     * @param id    identifiant du contrat
     * @return le contrat suspendu
     * @throws ValidationException si le contrat n'est pas actif
     * @throws NotFoundException si le contrat n'existe pas
     */
    public Contract suspend(SessionUser actor, Long id) {
        Policy.require(actor, CONTRACT_WRITE);
        return tx.inTransaction(() -> {
            Contract contract = get(actor, id); // réutilise la transaction en cours
            if (!contract.getStatus().isSuspendable()) {
                throw new ValidationException(Map.of("status", "Seul un contrat actif peut être suspendu."));
            }
            contract.setStatus(ContractStatus.SUSPENDU);
            return contractDao.update(contract);
        });
    }
}
