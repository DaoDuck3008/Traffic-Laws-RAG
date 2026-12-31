package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.LawSearchUseCase;
import com.example.tlrag.application.port.outbound.EmbeddingPort;
import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.application.port.outbound.LawSearchPort;
import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.RankFusion;
import com.example.tlrag.domain.model.SearchMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Tìm đoạn luật cho một câu hỏi: Elasticsearch cho biết đoạn nào liên quan (chỉ lấy id),
 * MySQL cho nội dung và mức phạt. Chưa có LLM ở đây.
 */
@Service
@RequiredArgsConstructor
public class LawSearchService implements LawSearchUseCase {

    // mỗi nhánh lấy rộng hơn số cần trả để bước gộp có cái mà chọn
    // Ví dụ: đoạn đúng đứng hạng 8 ở cả hai nhánh. Mỗi nhánh chỉ lấy 5 thì mất hẳn nó,
    // lấy 20 thì nó được cộng điểm từ cả hai và có thể vượt lên top 5
    private static final int CANDIDATES = 20;

    private final EmbeddingPort embedding;
    private final LawSearchPort search;
    private final LawRepositoryPort repository;

    @Override
    public List<LawDetail> search(String query, String subject, SearchMode mode, int limit) {
        // VECTOR và KEYWORD giữ lại để đo riêng từng cách, người dùng thật dùng HYBRID
        List<UUID> ids = switch (mode) {
            case VECTOR -> byVector(query, subject, limit);
            case KEYWORD -> search.searchByKeyword(query, subject, limit);
            // vector hiểu nghĩa ("uống rượu" ra "nồng độ cồn"), từ khóa bắt đúng chữ và chữ không dấu
            case HYBRID -> RankFusion.fuse(List.of(
                    byVector(query, subject, CANDIDATES),
                    search.searchByKeyword(query, subject, CANDIDATES)), limit);
        };
        // lấy mức phạt từ MySQL vì đó là bản gốc, index chỉ là bản sao để tìm
        return repository.findDetails(ids);
    }

    private List<UUID> byVector(String query, String subject, int limit) {
        // câu hỏi phải dùng đúng model đã tạo vector cho các đoạn, khác model thì so sánh vô nghĩa
        var vector = embedding.embed(List.of(query)).getFirst();
        return search.searchByVector(vector, subject, limit);
    }
}
