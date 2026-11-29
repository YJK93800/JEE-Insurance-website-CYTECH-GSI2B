package com.assurcy2000.service;

import com.assurcy2000.dao.GuaranteeDao;
import com.assurcy2000.dao.InsuranceTypeDao;
import com.assurcy2000.dto.InsuranceTypeRow;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.dto.request.InsuranceTypeRequest;
import com.assurcy2000.model.Guarantee;
import com.assurcy2000.model.InsuranceType;
import com.assurcy2000.persistence.HibernateTransactionRunner;
import com.assurcy2000.persistence.TransactionRunner;
import com.assurcy2000.security.Policy;
import com.assurcy2000.service.exceptions.NotFoundException;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.Strings;
import com.assurcy2000.util.Validation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.assurcy2000.security.Permission.INSURANCE_TYPE_MANAGE;

/**
 * Types d'assurance (section 2.3) : automobile, habitation…
 * Lecture du catalogue pour tout utilisateur connecté ; création, modification, activation et suppression par l'admin.
 * Les types sont des lignes de la table {@code type_assurance} : en ajouter un ne demande aucun changement de code.
 * <p>
 * Le format des saisies est vérifié par la servlet avec Validation ;
 * ici, les règles qui demandent la base : nom unique, garanties existantes, type utilisé par des contrats.
 */
public class InsuranceTypeService {

    private final InsuranceTypeDao insuranceTypeDao;
    private final GuaranteeDao guaranteeDao;
    private final TransactionRunner tx;

    /**
     * Crée le service avec ses DAO et des transactions Hibernate.
     */
    public InsuranceTypeService() {
        this(new InsuranceTypeDao(), new GuaranteeDao(), new HibernateTransactionRunner());
    }

    /**
     * Constructeur avec dépendances injectées (utilisé par les tests).
     *
     * @param insuranceTypeDao DAO des types d'assurance
     * @param guaranteeDao     DAO des garanties
     * @param tx               exécute le code dans une transaction
     */
    public InsuranceTypeService(InsuranceTypeDao insuranceTypeDao, GuaranteeDao guaranteeDao, TransactionRunner tx) {
        this.insuranceTypeDao = insuranceTypeDao;
        this.guaranteeDao = guaranteeDao;
        this.tx = tx;
    }

    /**
     * Types proposés à la souscription (actifs), avec leurs garanties.
     *
     * @param actor utilisateur connecté
     * @return les types actifs, triés par nom
     */
    public List<InsuranceType> listActive(SessionUser actor) {
        Policy.requireLoggedIn(actor);
        return tx.inTransaction(insuranceTypeDao::findAllActive);
    }

    /**
     * Tous les types, y compris désactivés (un ancien contrat peut en avoir un) : catalogue lisible par tout utilisateur connecté.
     *
     * @param actor utilisateur connecté
     * @return tous les types, triés par nom
     */
    public List<InsuranceType> listAll(SessionUser actor) {
        Policy.requireLoggedIn(actor);
        return tx.inTransaction(insuranceTypeDao::findAll);
    }

    /**
     * Page de gestion de l'admin : tous les types avec leurs garanties et leur nombre de contrats.
     * <p>
     * Droit requis : {@code INSURANCE_TYPE_MANAGE}.
     *
     * @param actor administrateur connecté
     * @return une carte par type, triées par nom
     */
    public List<InsuranceTypeRow> listForAdmin(SessionUser actor) {
        Policy.require(actor, INSURANCE_TYPE_MANAGE);
        return tx.inTransaction(() -> {
            Map<Long, Long> counts = insuranceTypeDao.countContractsByType();
            return insuranceTypeDao.findAll().stream()
                    .map(t -> new InsuranceTypeRow(t, counts.getOrDefault(t.getId(), 0L)))
                    .toList();
        });
    }

    /**
     * Garanties que l'admin peut cocher dans le formulaire (tout le catalogue, par nom).
     * <p>
     * Droit requis : {@code INSURANCE_TYPE_MANAGE}.
     *
     * @param actor administrateur connecté
     * @return toutes les garanties, actives ou non
     */
    public List<Guarantee> guaranteeChoices(SessionUser actor) {
        Policy.require(actor, INSURANCE_TYPE_MANAGE);
        return tx.inTransaction(guaranteeDao::findAllOrderByName);
    }

    /**
     * Un type avec ses garanties, pour le formulaire de modification.
     * <p>
     * Droit requis : {@code INSURANCE_TYPE_MANAGE}.
     *
     * @param actor administrateur connecté
     * @param id    identifiant du type
     * @return le type
     * @throws NotFoundException si le type n'existe pas
     */
    public InsuranceType get(SessionUser actor, Long id) {
        Policy.require(actor, INSURANCE_TYPE_MANAGE);
        return tx.inTransaction(() -> find(id));
    }

    /**
     * Crée un type d'assurance actif avec les garanties cochées.
     * <p>
     * Droit requis : {@code INSURANCE_TYPE_MANAGE}.
     *
     * @param actor administrateur connecté
     * @param req   saisie du formulaire
     * @return le type créé
     * @throws ValidationException si un champ est invalide, si aucune garantie n'est cochée, si une garantie n'existe
     *         plus ou si le nom est déjà pris
     */
    public InsuranceType create(SessionUser actor, InsuranceTypeRequest req) {
        Policy.require(actor, INSURANCE_TYPE_MANAGE);
        String name = checkFields(req);
        return tx.inTransaction(() -> {
            checkNameFree(name, null);
            InsuranceType t = new InsuranceType(name, Strings.blankToNull(req.description()), req.basePrice());
            t.getGuarantees().addAll(findGuarantees(req.guaranteeIds()));
            return insuranceTypeDao.save(t);
        });
    }

    /**
     * Modifie un type. Les contrats existants ne changent pas : leur prime et leurs garanties souscrites
     * sont enregistrées dans le contrat. Une garantie retirée du type n'est plus proposée dans le formulaire
     * de contrat ; un contrat qui l'avait la perd s'il est ensuite modifié par un agent.
     * <p>
     * Droit requis : {@code INSURANCE_TYPE_MANAGE}.
     *
     * @param actor administrateur connecté
     * @param id    identifiant du type
     * @param req   saisie du formulaire
     * @return le type modifié
     * @throws NotFoundException si le type n'existe pas
     * @throws ValidationException si un champ est invalide, si aucune garantie n'est cochée, si une garantie n'existe
     *         plus ou si le nom est déjà pris
     */
    public InsuranceType update(SessionUser actor, Long id, InsuranceTypeRequest req) {
        Policy.require(actor, INSURANCE_TYPE_MANAGE);
        String name = checkFields(req);
        return tx.inTransaction(() -> {
            InsuranceType t = find(id);
            checkNameFree(name, id);
            Set<Guarantee> guarantees = findGuarantees(req.guaranteeIds());
            t.setName(name);
            t.setDescription(Strings.blankToNull(req.description()));
            t.setBasePrice(req.basePrice());
            // modifier la collection chargée (pas la remplacer) : Hibernate ne réécrit que les lignes changées
            t.getGuarantees().retainAll(guarantees);
            t.getGuarantees().addAll(guarantees);
            return insuranceTypeDao.update(t);
        });
    }

    /**
     * Active ou désactive un type : un type désactivé n'est plus proposé pour un nouveau contrat.
     * <p>
     * Droit requis : {@code INSURANCE_TYPE_MANAGE}.
     *
     * @param actor administrateur connecté
     * @param id     identifiant du type
     * @param active {@code true} pour activer, {@code false} pour désactiver
     * @return le type modifié
     * @throws NotFoundException si le type n'existe pas
     */
    public InsuranceType setActive(SessionUser actor, Long id, boolean active) {
        Policy.require(actor, INSURANCE_TYPE_MANAGE);
        return tx.inTransaction(() -> {
            InsuranceType t = find(id);
            t.setActive(active);
            return insuranceTypeDao.update(t);
        });
    }

    /**
     * Supprime un type qu'aucun contrat n'utilise (sinon il faut le désactiver).
     * Ses liens avec les garanties sont supprimés par la base (ON DELETE CASCADE), pas les garanties.
     * @return le nom du type supprimé, pour le message de confirmation
     * @param actor administrateur connecté
     * @param id    identifiant du type
     * @throws NotFoundException si le type n'existe pas
     * @throws ValidationException si des contrats utilisent ce type
     */
    public String delete(SessionUser actor, Long id) {
        Policy.require(actor, INSURANCE_TYPE_MANAGE);
        return tx.inTransaction(() -> {
            InsuranceType t = find(id);
            if (insuranceTypeDao.isUsedByContract(id)) {
                throw new ValidationException(Map.of("id", "Le type « " + t.getName()
                        + " » est utilisé par des contrats : désactivez-le plutôt que de le supprimer."));
            }
            insuranceTypeDao.delete(t);
            return t.getName();
        });
    }

    /**
     * @param id identifiant du type
     * @return le type, avec ses garanties
     * @throws NotFoundException si l'id est {@code null} ou si le type n'existe pas
     */
    private InsuranceType find(Long id) {
        if (id == null) throw new NotFoundException("Type d'assurance introuvable.");
        return insuranceTypeDao.findById(id).orElseThrow(() -> new NotFoundException("Type d'assurance introuvable."));
    }

    /**
     * Contrôles sans base, en filet de sécurité si la servlet a laissé passer quelque chose.
     * Au moins une garantie : un contrat doit en avoir une, un type sans garantie ne pourrait pas être souscrit.
     * @return le nom nettoyé
     * @param req saisie du formulaire
     * @throws ValidationException si un contrôle échoue
     */
    private static String checkFields(InsuranceTypeRequest req) {
        Map<String, String> errors = new HashMap<>();
        String name = Validation.insuranceTypeName(req.name(), errors);
        Validation.description(req.description(), errors);
        if (req.basePrice() == null || req.basePrice().signum() <= 0) {
            errors.put("basePrice", "Le prix de base doit être un montant positif.");
        }
        if (req.guaranteeIds().isEmpty()) {
            errors.put("guaranteeIds", "Cochez au moins une garantie.");
        }
        if (!errors.isEmpty()) throw new ValidationException(errors);
        return name;
    }

    /**
     * Les garanties cochées ; erreur si l'une n'existe pas (supprimée entre-temps, ou id forgé).
     *
     * @param ids identifiants des garanties cochées
     * @return les garanties
     * @throws ValidationException si une garantie n'existe pas
     */
    private Set<Guarantee> findGuarantees(Set<Long> ids) {
        Set<Guarantee> result = new HashSet<>();
        for (Long gid : ids) {
            result.add(guaranteeDao.findById(gid).orElseThrow(() -> new ValidationException(
                    Map.of("guaranteeIds", "Une des garanties cochées n'existe plus. Rechargez la page."))));
        }
        return result;
    }

    /**
     * Nom unique, sans tenir compte du type en cours de modification (selfId).
     *
     * @param name   nom à vérifier
     * @param selfId id du type modifié ({@code null} en création)
     * @throws ValidationException si un autre type porte déjà ce nom
     */
    private void checkNameFree(String name, Long selfId) {
        insuranceTypeDao.findByName(name)
                .filter(other -> !other.getId().equals(selfId))
                .ifPresent(other -> {
                    throw new ValidationException(Map.of("name", "Un type d'assurance porte déjà ce nom."));
                });
    }
}
