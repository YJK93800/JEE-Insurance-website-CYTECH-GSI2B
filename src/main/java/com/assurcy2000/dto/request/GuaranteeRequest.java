package com.assurcy2000.dto.request;

import java.math.BigDecimal;

/**
 * Saisie du formulaire de garantie ({@code agent/guarantees.jsp}), déjà nettoyée par la
 * servlet ({@code Validation}).
 *
 * @param name          nom de la garantie
 * @param description   description de la garantie
 * @param coverageLimit plafond ; {@code null} si laissé vide
 * @param deductible    franchise ; {@code null} si laissée vide
 */
public record GuaranteeRequest(String name, String description, BigDecimal coverageLimit, BigDecimal deductible) { }
