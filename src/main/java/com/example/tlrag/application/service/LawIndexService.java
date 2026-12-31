package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.LawIndexUseCase;
import com.example.tlrag.application.port.outbound.EmbeddingPort;
import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.application.port.outbound.LawSearchPort;
import com.example.tlrag.domain.model.SearchEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Dựng index tìm kiếm từ MySQL: đọc đoạn, tạo vector, ghi vào Elasticsearch. Chạy lại khi dữ
 * liệu luật, cách ghép chữ (SearchableChunk.text) hoặc model embedding thay đổi.
 */
@Service
@RequiredArgsConstructor
public class LawIndexService implements LawIndexUseCase {

    // gửi theo lô để một request không quá lâu khi chạy bằng CPU
    private static final int BATCH = 16;

    private final LawRepositoryPort repository;
    private final EmbeddingPort embedding;
    private final LawSearchPort search;

    @Override
    public int rebuildIndex() {
        // chỉ đoạn vi phạm; khoản 12, 13 toàn số điểm, số khoản nên đưa vào chỉ gây nhiễu
        var chunks = repository.findSearchable();
        var entries = chunks.stream().flatMap(chunk -> chunk.entries().stream()).toList();
        // vectors.get(i) là vector của entries.get(i), hai danh sách phải luôn cùng thứ tự
        var vectors = new ArrayList<List<Float>>();
        for (int from = 0; from < entries.size(); from += BATCH) {
            var batch = entries.subList(from, Math.min(from + BATCH, entries.size()));
            vectors.addAll(embedding.embed(batch.stream().map(SearchEntry::text).toList()));
        }
        // tạo đủ vector rồi mới đụng tới index, Ollama lỗi giữa chừng thì index cũ còn nguyên
        search.rebuild(entries, vectors);
        return chunks.size();
    }
}
