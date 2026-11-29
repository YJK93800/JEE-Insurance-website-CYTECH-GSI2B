package com.assurcy2000.service;

import com.assurcy2000.dao.PaymentDao;
import com.assurcy2000.model.Contract;
import com.assurcy2000.model.Payment;
import com.assurcy2000.model.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Échéancier d'un contrat : la prime est mensuelle, donc une échéance par mois de la période.
 * <ul>
 *   <li>1re échéance à la date de début, puis le même jour chaque mois ({@code début.plusMonths(i)}),
 *       tant que la date ne dépasse pas la fin du contrat.
 *       Ex. du 01/01/2026 au 31/12/2026 : 12 échéances, du 01/01 au 01/12.</li>
 *   <li>Montant de chaque échéance = prime du contrat.</li>
 * </ul>
 * Appelé par {@link ContractService}, dans sa transaction (aucune vérification de droits ici) :
 * création / renouvellement → {@link #generate} ; modification → {@link #resync} ;
 * résiliation → {@link #cancelAfter}.
 * Les échéances déjà payées ou annulées ne sont jamais modifiées.
 */
public class PaymentSchedule {

    private final PaymentDao paymentDao;

    /**
     * @param paymentDao DAO des paiements
     */
    public PaymentSchedule(PaymentDao paymentDao) {
        this.paymentDao = paymentDao;
    }

    /**
     * Dates d'échéance d'une période : début, début + 1 mois… jusqu'à la date de fin incluse.
     *
     * @param start date de début du contrat
     * @param end   date de fin du contrat (incluse)
     * @return les dates d'échéance, de la plus ancienne à la plus récente
     */
    public static List<LocalDate> dueDates(LocalDate start, LocalDate end) {
        List<LocalDate> dates = new ArrayList<>();
        // plusMonths(i) depuis le début (et pas « date précédente + 1 mois ») : un contrat qui commence
        // le 31 a ses échéances le 31 quand le mois en a un, sinon le dernier jour du mois (28/02, 30/04…).
        for (int i = 0; !start.plusMonths(i).isAfter(end); i++) {
            dates.add(start.plusMonths(i));
        }
        return dates;
    }

    /**
     * Crée toutes les échéances d'un nouveau contrat (création ou renouvellement).
     *
     * <p>
     * Aucune échéance n'est créée si la prime est nulle ou absente.
     *
     * @param contract contrat qui vient d'être enregistré
     */
    public void generate(Contract contract) {
        if (!hasPremium(contract)) return; // contrainte chk_paiement_montant : montant > 0
        for (LocalDate date : dueDates(contract.getStartDate(), contract.getEndDate())) {
            paymentDao.save(new Payment(contract.getPremium(), date, contract));
        }
    }

    /**
     * Après une modification du contrat (dates ou prime) : remet l'échéancier en accord.
     * <ul>
     *   <li>échéance à venir ({@code EN_ATTENTE}) toujours dans la période : montant = nouvelle prime ;</li>
     *   <li>échéance non payée ({@code EN_ATTENTE} ou {@code EN_RETARD}) hors de la nouvelle période : supprimée ;</li>
     *   <li>date de la nouvelle période sans échéance : échéance créée.</li>
     * </ul>
     * Les échéances {@code EFFECTUE} et {@code ANNULE} restent telles quelles.
     *
     * @param contract contrat modifié
     */
    public void resync(Contract contract) {
        Set<LocalDate> wanted = hasPremium(contract)
                ? new HashSet<>(dueDates(contract.getStartDate(), contract.getEndDate()))
                : Set.of();
        Set<LocalDate> covered = new HashSet<>();

        for (Payment p : paymentDao.findByContract(contract.getId())) {
            boolean unpaid = p.getStatus().isUnpaid();
            if (unpaid && !wanted.contains(p.getDueDate())) {
                paymentDao.delete(p);
                continue;
            }
            if (p.getStatus() == PaymentStatus.EN_ATTENTE) {
                p.setAmount(contract.getPremium());
            }
            covered.add(p.getDueDate());
        }

        for (LocalDate date : dueDates(contract.getStartDate(), contract.getEndDate())) {
            if (wanted.contains(date) && !covered.contains(date)) {
                paymentDao.save(new Payment(contract.getPremium(), date, contract));
            }
        }
    }

    /**
     * Résiliation : les échéances non payées dont la date est après la résiliation sont annulées.
     * Celles d'avant (déjà dues) restent à payer.
     *
     * @param contract        contrat résilié
     * @param terminationDate date de résiliation
     * @return nombre d'échéances annulées
     */
    public int cancelAfter(Contract contract, LocalDate terminationDate) {
        int cancelled = 0;
        for (Payment p : paymentDao.findByContract(contract.getId())) {
            if (p.getStatus().isUnpaid() && p.getDueDate().isAfter(terminationDate)) {
                p.setStatus(PaymentStatus.ANNULE);
                cancelled++;
            }
        }
        return cancelled;
    }

    /**
     * @param contract contrat
     * @return {@code true} si la prime est renseignée et strictement positive
     */
    private static boolean hasPremium(Contract contract) {
        return contract.getPremium() != null && contract.getPremium().compareTo(BigDecimal.ZERO) > 0;
    }
}
