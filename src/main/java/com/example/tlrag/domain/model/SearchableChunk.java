package com.example.tlrag.domain.model;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/** Đoạn luật đem đi đánh index. */
public record SearchableChunk(UUID id, String context, String content, List<String> subjects,
        LocalDate effectiveFrom, LocalDate effectiveTo, List<String> questions) {

    // kèm tiêu đề điều và câu dẫn khoản để đoạn đọc riêng vẫn có nghĩa
    public String text() {
        return context + "\n" + content;
    }

    /**
     * Mỗi cách hỏi là một dòng riêng, có vector riêng. Ghép hết vào một dòng thì vector
     * thành trung bình của mọi ý và không khớp hẳn với câu nào.
     */
    public List<SearchEntry> entries() {
        return Stream.concat(Stream.of(text()), questions.stream())
                .map(line -> new SearchEntry(id, line, subjects, effectiveFrom, effectiveTo))
                .toList();
    }
}
