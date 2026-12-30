package com.example.tlrag.domain.model;

public record Penalty(Long fineMin, Long fineMax, Integer pointsDeducted,
        Integer suspendMinMonths, Integer suspendMaxMonths, String extraPenalty) {
}
