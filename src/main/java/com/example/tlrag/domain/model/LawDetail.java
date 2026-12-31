package com.example.tlrag.domain.model;

import java.util.List;
import java.util.UUID;

/** Đoạn luật đầy đủ để trả cho người hỏi; penalty lấy từ MySQL, không lấy từ Elasticsearch. */
public record LawDetail(UUID id, String citation, String context, String content, List<String> subjects,
        String amendedBy, Penalty penalty) {
}
