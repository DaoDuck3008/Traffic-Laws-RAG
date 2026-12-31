package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "law_chunk")
@Getter
@Setter
@NoArgsConstructor
public class LawChunkEntity {

    @Id
    private UUID id;
    private UUID documentId;
    private String chunkType;
    private String citation;
    private Integer article;
    private Integer clause;
    private String point;

    @Column(columnDefinition = "text")
    private String content;

    @Column(columnDefinition = "text")
    private String context;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> subjects;

    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private String amendedBy;
    private Instant createdAt;
}
