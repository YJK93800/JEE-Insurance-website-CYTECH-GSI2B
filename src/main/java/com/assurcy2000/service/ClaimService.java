package com.assurcy2000.service;

import com.assurcy2000.dao.ClaimAttachmentDao;
import com.assurcy2000.dao.ClaimCommentDao;
import com.assurcy2000.dao.ClaimDao;
import com.assurcy2000.dao.ClaimHistoryDao;
import com.assurcy2000.dao.ContractDao;
import com.assurcy2000.dao.UserDao;
import com.assurcy2000.dto.ClaimSearchResult;
import com.assurcy2000.dto.request.DeclareClaimRequest;
import com.assurcy2000.dto.request.UploadedFile;
import com.assurcy2000.model.Claim;
import com.assurcy2000.model.ClaimAttachment;
import com.assurcy2000.model.ClaimComment;
import com.assurcy2000.model.ClaimHistory;
import com.assurcy2000.model.Contract;
import com.assurcy2000.model.User;
import com.assurcy2000.model.enums.ClaimStatus;
import com.assurcy2000.model.enums.ContractStatus;
import com.assurcy2000.persistence.HibernateTransactionRunner;
import com.assurcy2000.persistence.TransactionRunner;
import com.assurcy2000.security.Policy;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.service.exceptions.NotFoundException;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.AttachmentStorage;
import com.assurcy2000.util.Validation;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.assurcy2000.security.Permission.*;

public class ClaimService {

    /** Numéros de sinistre : SIN-<année>-<compteur sur 6 chiffres>, ex. SIN-2026-000001 (voir ReferenceNumbers). */
    static final String NUMBER_PREFIX = "SIN-";
    static final int NUMBER_DIGITS = 6;

    private final ClaimDao claimDao;
    private final ClaimHistoryDao historyDao;
    private final ClaimCommentDao commentDao;
    private final ClaimAttachmentDao attachmentDao;
    private final ContractDao contractDao;
    private final UserDao userDao;
    private final AttachmentStorage storage;
    private final TransactionRunner tx;

    public ClaimService() {
        this(new ClaimDao(), new ClaimHistoryDao(), new ClaimCommentDao(), new ClaimAttachmentDao(),
                new ContractDao(), new UserDao(), new AttachmentStorage(), new HibernateTransactionRunner());
    }

    public ClaimService(ClaimDao claimDao, ClaimHistoryDao historyDao, ClaimCommentDao commentDao,
                        ClaimAttachmentDao attachmentDao, ContractDao contractDao, UserDao userDao,
                        AttachmentStorage storage, TransactionRunner tx) {
        this.claimDao = claimDao;
        this.historyDao = historyDao;
        this.commentDao = commentDao;
        this.attachmentDao = attachmentDao;
        this.contractDao = contractDao;
        this.userDao = userDao;
        this.storage = storage;
        this.tx = tx;
    }

    public List<Claim> listFor(SessionUser actor) {
        if (Policy.readsAll(actor, CLAIM_READ_ALL, CLAIM_READ_OWN)) return tx.inTransaction(claimDao::findAll);
        return tx.inTransaction(() -> claimDao.findByClient(actor.id()));
    }

    /**
     * Liste de l'agent / l'admin : recherche par mot-clé (numéro du sinistre ou du contrat, prénom ou nom
     * du client, sans tenir compte de la casse), puis filtre par statut (null = tous).
     * Les compteurs par statut portent sur la recherche seule, pour les onglets.
     */
    public ClaimSearchResult search(SessionUser actor, String keyword, ClaimStatus status) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<Claim> matches = listFor(actor).stream()
                .filter(c -> q.isEmpty() || matchesKeyword(c, q))
                .toList();

        Map<ClaimStatus, Long> counts = new EnumMap<>(ClaimStatus.class);
        for (ClaimStatus s : ClaimStatus.values()) counts.put(s, 0L);
        for (Claim c : matches) counts.merge(c.getStatus(), 1L, Long::sum);

        List<Claim> shown = status == null ? matches
                : matches.stream().filter(c -> c.getStatus() == status).toList();
        return new ClaimSearchResult(shown, status, matches.size(), counts);
    }

    private static boolean matchesKeyword(Claim c, String q) {
        User client = c.getContract().getClient();
        return contains(c.getNumber(), q)
                || contains(c.getContract().getNumber(), q)
                || contains(client.getFirstName() + " " + client.getLastName(), q);
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }

    public Claim get(SessionUser actor, Long id) {
        return tx.inTransaction(() -> claimDao.findById(id)
                .filter(c -> Policy.canRead(actor, CLAIM_READ_ALL, CLAIM_READ_OWN, c.getContract().getClient().getId()))
                .orElseThrow(() -> new NotFoundException("Sinistre introuvable.")));
    }

    /** Changements de statut d'un sinistre, du plus ancien au plus récent (mêmes droits de lecture que get). */
    public List<ClaimHistory> history(SessionUser actor, Long id) {
        return tx.inTransaction(() -> {
            get(actor, id);
            return historyDao.findByClaim(id);
        });
    }

    /**
     * Commentaires internes d'un sinistre, du plus ancien au plus récent.
     * Notes de travail des agents : lisibles par l'agent et l'admin, jamais par le client.
     */
    public List<ClaimComment> comments(SessionUser actor, Long id) {
        Policy.require(actor, CLAIM_READ_ALL);
        return tx.inTransaction(() -> {
            get(actor, id);
            return commentDao.findByClaim(id);
        });
    }

    /** Ajoute un commentaire de l'agent connecté, quel que soit le statut du sinistre. */
    public ClaimComment addComment(SessionUser actor, Long id, String text) {
        Policy.require(actor, CLAIM_UPDATE);
        Map<String, String> errors = new LinkedHashMap<>();
        String content = Validation.comment(text, errors); // déjà vérifié par la servlet : filet de sécurité
        if (!errors.isEmpty()) throw new ValidationException(errors);
        return tx.inTransaction(() -> {
            Claim claim = get(actor, id);
            return commentDao.save(new ClaimComment(content, claim, userDao.getReference(actor.id())));
        });
    }

    // ---------------------------------------------------------------- pièces justificatives

    /** Pièces justificatives d'un sinistre (mêmes droits de lecture que get). */
    public List<ClaimAttachment> attachments(SessionUser actor, Long claimId) {
        return tx.inTransaction(() -> {
            get(actor, claimId);
            return attachmentDao.findByClaim(claimId);
        });
    }

    /** Une pièce justificative, si l'utilisateur peut lire son sinistre ; sinon « introuvable ». */
    public ClaimAttachment attachment(SessionUser actor, Long attachmentId) {
        return tx.inTransaction(() -> {
            ClaimAttachment attachment = attachmentDao.findById(attachmentId)
                    .orElseThrow(() -> new NotFoundException("Pièce justificative introuvable."));
            get(actor, attachment.getClaim().getId());
            return attachment;
        });
    }

    /** Emplacement du fichier d'une pièce justificative sur le disque. */
    public Path fileOf(ClaimAttachment attachment) {
        return storage.resolve(attachment.getPath());
    }

    /**
     * Le client ajoute des pièces à l'un de ses sinistres, tant que le dossier n'est pas tranché
     * (DECLARE ou EN_ANALYSE), dans la limite de MAX_FILES pièces par sinistre.
     */
    public List<ClaimAttachment> addAttachments(SessionUser actor, Long claimId, List<UploadedFile> files) {
        Policy.require(actor, CLAIM_CREATE_OWN);
        if (files.isEmpty()) {
            throw new ValidationException(Map.of("attachments", "Choisissez au moins un fichier."));
        }
        List<String> stored = new ArrayList<>();
        try {
            return tx.inTransaction(() -> {
                Claim claim = get(actor, claimId);
                if (!claim.getStatus().isUnderReview()) {
                    throw new ValidationException(Map.of("attachments",
                            "Le dossier est traité : il n'est plus possible d'ajouter des pièces."));
                }
                Map<String, String> errors = new LinkedHashMap<>();
                // Mêmes règles que la servlet, mais avec le nombre de pièces déjà en base
                List<AttachmentStorage.Kind> kinds = Validation.attachments(files, attachmentDao.countByClaim(claimId), errors);
                if (!errors.isEmpty()) throw new ValidationException(errors);
                return saveAttachments(claim, files, kinds, stored);
            });
        } catch (RuntimeException e) {
            stored.forEach(storage::deleteQuietly);   // transaction annulée : pas de fichier orphelin
            throw e;
        }
    }

    /** Copie les fichiers sur le disque puis les enregistre en base ; stored reçoit les chemins écrits. */
    private List<ClaimAttachment> saveAttachments(Claim claim, List<UploadedFile> files,
                                                  List<AttachmentStorage.Kind> kinds, List<String> stored) {
        List<ClaimAttachment> saved = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            UploadedFile file = files.get(i);
            AttachmentStorage.Kind kind = kinds.get(i);
            String path = storage.store(claim.getId(), kind, file);
            stored.add(path);
            saved.add(attachmentDao.save(new ClaimAttachment(
                    Validation.fileName(file.name()), path, kind.mimeType(), file.size(), claim)));
        }
        return saved;
    }

    // ---------------------------------------------------------------- déclaration

    public Claim declare(SessionUser actor, DeclareClaimRequest req) {
        return declare(actor, req, List.of());
    }

    /**
     * Vérification du contrat et des fichiers + numéro + insertion du sinistre, de l'historique
     * et des pièces : une seule transaction. Si elle échoue, les fichiers déjà copiés sont supprimés.
     */
    public Claim declare(SessionUser actor, DeclareClaimRequest req, List<UploadedFile> files) {
        Policy.require(actor, CLAIM_CREATE_OWN);
        List<String> stored = new ArrayList<>();
        try {
            return tx.inTransaction(() -> doDeclare(actor, req, files, stored));
        } catch (RuntimeException e) {
            stored.forEach(storage::deleteQuietly);
            throw e;
        }
    }

    private Claim doDeclare(SessionUser actor, DeclareClaimRequest req, List<UploadedFile> files, List<String> stored) {
        Map<String, String> errors = new LinkedHashMap<>();

        // Champs obligatoires : déjà vérifiés et convertis par la servlet (filet de sécurité)
        if (req.contractId() == null) errors.put("contractId", "Choisissez un contrat.");
        if (req.claimDate() == null) errors.put("claimDate", "La date du sinistre est obligatoire.");
        else if (req.claimDate().isAfter(LocalDate.now())) {
            errors.put("claimDate", "La date du sinistre ne peut pas être dans le futur.");
        }
        if (req.type() == null) errors.put("type", "Type de sinistre invalide.");
        String description = Validation.claimDescription(req.description(), errors);
        if (req.estimatedAmount() == null || req.estimatedAmount().signum() <= 0) {
            errors.put("estimatedAmount", "Le montant estimé est obligatoire.");
        }

        // Règles qui demandent la base : contrat du client, actif, et sinistre pendant le contrat
        Contract contract = null;
        if (req.contractId() != null) {
            contract = contractDao.findById(req.contractId()).orElse(null);
            if (contract == null || !contract.getClient().getId().equals(actor.id())) {
                errors.put("contractId", "Contrat introuvable.");
                contract = null;
            } else if (contract.getStatus() != ContractStatus.ACTIF) {
                errors.put("contractId", "Ce contrat n'est pas actif.");
            }
        }
        if (contract != null && !errors.containsKey("claimDate") && req.claimDate().isBefore(contract.getStartDate())) {
            errors.put("claimDate", "Le sinistre est antérieur au début du contrat.");
        }

        List<AttachmentStorage.Kind> kinds = Validation.attachments(files, 0, errors);

        if (!errors.isEmpty()) throw new ValidationException(errors);

        Claim claim = claimDao.save(new Claim(nextNumber(), req.claimDate(), description, req.type(),
                req.estimatedAmount(), contract));
        record(claim, null, ClaimStatus.DECLARE, actor);
        saveAttachments(claim, files, kinds, stored);
        return claim;
    }

    public Claim changeStatus(SessionUser actor, Long id, ClaimStatus next) {
        Policy.require(actor, CLAIM_UPDATE);
        return tx.inTransaction(() -> {
            Claim claim = get(actor, id);
            if (!claim.getStatus().canMoveTo(next)) {
                throw new ValidationException(Map.of("status",
                        "Passage de " + claim.getStatus() + " à " + next + " impossible."));
            }
            ClaimStatus previous = claim.getStatus();
            claim.setStatus(next);
            claim.setAgent(userDao.getReference(actor.id()));
            Claim updated = claimDao.update(claim);
            record(updated, previous, next, actor);
            return updated;
        });
    }

    /** amount : déjà vérifié par la servlet (Validation.amount) ; revérifié ici en filet de sécurité. */
    public Claim indemnify(SessionUser actor, Long id, BigDecimal amount) {
        Policy.require(actor, CLAIM_UPDATE);
        if (amount == null || amount.signum() <= 0 || amount.compareTo(Validation.CLAIM_AMOUNT_MAX) > 0) {
            throw new ValidationException(Map.of("amount", "Le montant de l'indemnisation n'est pas valide."));
        }
        return tx.inTransaction(() -> {
            Claim claim = get(actor, id);
            if (claim.getStatus() != ClaimStatus.ACCEPTE) {
                throw new ValidationException(Map.of("status", "Seul un sinistre accepté peut être indemnisé."));
            }
            claim.setIndemnifiedAmount(amount);
            claim.setIndemnificationDate(LocalDate.now());
            claim.setStatus(ClaimStatus.INDEMNISE);
            claim.setAgent(userDao.getReference(actor.id()));
            Claim updated = claimDao.update(claim);
            record(updated, ClaimStatus.ACCEPTE, ClaimStatus.INDEMNISE, actor);
            return updated;
        });
    }

    /** Trace un changement de statut dans historique_sinistre, dans la transaction en cours. */
    private void record(Claim claim, ClaimStatus from, ClaimStatus to, SessionUser actor) {
        historyDao.save(new ClaimHistory(claim, from, to, userDao.getReference(actor.id())));
    }

    /** Numéro suivant de l'année en cours, ex. SIN-2026-000001. */
    private String nextNumber() {
        return ReferenceNumbers.next(NUMBER_PREFIX, NUMBER_DIGITS, claimDao::findMaxNumberWithPrefix);
    }
}
