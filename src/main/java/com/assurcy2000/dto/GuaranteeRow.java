package com.assurcy2000.dto;

import com.assurcy2000.model.Guarantee;

import java.math.BigDecimal;

/**
 * Une ligne de la liste des garanties ({@code agent/guarantees.jsp}) : la garantie et le nombre
 * de contrats qui l'utilisent (une garantie utilisée ne peut pas être supprimée).
 * <p>
 * Classe à getters (et pas un record) pour être lue par l'EL des JSP.
 */
public class GuaranteeRow {

    /** Garantie de la ligne. */
    private final Guarantee guarantee;
    /** Nombre de contrats qui utilisent la garantie. */
    private final long contractCount;

    /**
     * Crée une ligne de la liste des garanties.
     *
     * @param guarantee     garantie de la ligne
     * @param contractCount nombre de contrats qui utilisent la garantie
     */
    public GuaranteeRow(Guarantee guarantee, long contractCount) {
        this.guarantee = guarantee;
        this.contractCount = contractCount;
    }

    /** @return identifiant de la garantie */
    public Long getId() { return guarantee.getId(); }
    /** @return nom de la garantie */
    public String getName() { return guarantee.getName(); }
    /** @return description de la garantie */
    public String getDescription() { return guarantee.getDescription(); }
    /** @return plafond de la garantie ({@code null} si non défini) */
    public BigDecimal getCoverageLimit() { return guarantee.getCoverageLimit(); }
    /** @return franchise de la garantie ({@code null} si non définie) */
    public BigDecimal getDeductible() { return guarantee.getDeductible(); }
    /** @return {@code true} si la garantie est active */
    public boolean isActive() { return guarantee.isActive(); }
    /** @return nombre de contrats qui utilisent la garantie */
    public long getContractCount() { return contractCount; }
    /** @return {@code true} si aucun contrat n'utilise la garantie (suppression possible) */
    public boolean isDeletable() { return contractCount == 0; }
}
