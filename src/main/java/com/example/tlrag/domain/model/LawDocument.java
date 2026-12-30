package com.example.tlrag.domain.model;

import java.time.LocalDate;

public record LawDocument(String code, String title, LocalDate issuedDate,
        LocalDate effectiveFrom, String sourceUrl) {
}
