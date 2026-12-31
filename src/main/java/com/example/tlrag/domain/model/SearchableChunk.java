package com.example.tlrag.domain.model;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Đoạn luật đem đi đánh index. */
public record SearchableChunk(UUID id, String context, String content, List<String> subjects,
        LocalDate effectiveFrom, LocalDate effectiveTo) {

    // kèm tiêu đề điều và câu dẫn khoản để đoạn đọc riêng vẫn có nghĩa
    public String text() {
        return context + "\n" + content;
    }
}
