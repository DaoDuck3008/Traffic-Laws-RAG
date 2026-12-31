package com.example.tlrag.domain.model;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Một dòng trong index. Mỗi đoạn luật có nhiều dòng: một dòng nguyên văn và mỗi cách
 * hỏi một dòng, tất cả trỏ về cùng chunkId.
 */
public record SearchEntry(UUID chunkId, String text, List<String> subjects,
        LocalDate effectiveFrom, LocalDate effectiveTo) {
}
