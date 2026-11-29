package com.assurcy2000.dto;

import com.assurcy2000.model.Guarantee;
import com.assurcy2000.model.InsuranceType;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Une carte de la liste des types d'assurance ({@code admin/types.jsp}) : le type et le nombre
 * de contrats qui l'utilisent (un type utilisé ne peut pas être supprimé, seulement désactivé).
 * <p>
 * Classe à getters (et pas un record) pour être lue par l'EL des JSP.
 */
public class InsuranceTypeRow {

    /** Type d'assurance de la carte. */
    private final InsuranceType type;
    /** Nombre de contrats qui utilisent le type. */
    private final long contractCount;

    /**
     * Crée une carte de la liste des types d'assurance.
     *
     * @param type          type d'assurance de la carte
     * @param contractCount nombre de contrats qui utilisent le type
     */
    public InsuranceTypeRow(InsuranceType type, long contractCount) {
        this.type = type;
        this.contractCount = contractCount;
    }

    /** @return identifiant du type */
    public Long getId() { return type.getId(); }
    /** @return nom du type */
    public String getName() { return type.getName(); }
    /** @return description du type */
    public String getDescription() { return type.getDescription(); }
    /** @return prix de base du type */
    public BigDecimal getBasePrice() { return type.getBasePrice(); }
    /** @return {@code true} si le type est actif (proposé pour un nouveau contrat) */
    public boolean isActive() { return type.isActive(); }
    /** @return garanties proposées avec ce type */
    public Set<Guarantee> getGuarantees() { return type.getGuarantees(); }
    /** @return nombre de contrats qui utilisent le type */
    public long getContractCount() { return contractCount; }
    /** @return {@code true} si aucun contrat n'utilise le type (suppression possible) */
    public boolean isDeletable() { return contractCount == 0; }
}
