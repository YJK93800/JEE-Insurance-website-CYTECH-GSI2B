package com.assurcy2000.dto;

import java.time.LocalDate;

/** status : nom de l'enum (classe CSS du badge) ; statusLabel : libellé affiché. */
public record HistoryEntry(LocalDate date, String type, String reference, String link,
                           String status, String statusLabel) { }
