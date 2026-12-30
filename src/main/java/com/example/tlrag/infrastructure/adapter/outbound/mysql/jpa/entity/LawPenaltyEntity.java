package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "law_penalty")
@Getter
@Setter
@NoArgsConstructor
public class LawPenaltyEntity {

    @Id
    private UUID chunkId;
    private Long fineMin;
    private Long fineMax;
    private Integer pointsDeducted;
    private Integer suspendMinMonths;
    private Integer suspendMaxMonths;
    private String extraPenalty;
}
