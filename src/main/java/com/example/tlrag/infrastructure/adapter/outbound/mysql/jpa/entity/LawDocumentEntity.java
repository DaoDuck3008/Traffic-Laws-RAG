package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "law_document")
@Getter
@Setter
@NoArgsConstructor
public class LawDocumentEntity {

    @Id
    private UUID id;
    private String code;
    private String title;
    private LocalDate issuedDate;
    private LocalDate effectiveFrom;
    private String sourceUrl;
    private Instant createdAt;
}
