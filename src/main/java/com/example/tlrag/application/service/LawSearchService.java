package com.example.tlrag.application.service;

import com.example.tlrag.application.exception.ServiceUnavailableException;
import com.example.tlrag.application.port.inbound.LawSearchUseCase;
import com.example.tlrag.application.port.outbound.EmbeddingPort;
import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.application.port.outbound.LawSearchPort;
import com.example.tlrag.application.port.outbound.QueryRewritePort;
import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.RankFusion;
import com.example.tlrag.domain.model.SearchMode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Tìm đoạn luật cho một câu hỏi: Elasticsearch cho biết đoạn nào liên quan (chỉ lấy id),
 * MySQL cho nội dung và mức phạt. LLM chỉ dùng để viết lại
 * câu hỏi, không quyết định đoạn nào được chọn.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LawSearchService implements LawSearchUseCase {

    // mỗi nhánh lấy rộng hơn số cần trả để bước gộp có cái mà chọn
    // Ví dụ: đoạn đúng đứng hạng 8 ở cả hai nhánh. Mỗi nhánh chỉ lấy 5 thì mất hẳn nó,
    // lấy 20 thì nó được cộng điểm từ cả hai và có thể vượt lên top 5
    private static final int CANDIDATES = 20;
    private static final int MAX_QUERY = 500;

    private final EmbeddingPort embedding;
    private final LawSearchPort search;
    private final LawRepositoryPort repository;
    private final QueryRewritePort rewriter;

    @Override
    public List<LawDetail> search(List<String> queries, String subject, SearchMode mode, int limit) {
        // câu hỏi phải dùng đúng model đã tạo vector cho các đoạn, khác model thì so sánh vô nghĩa
        var vectors = mode == SearchMode.KEYWORD ? List.<List<Float>>of() : embedding.embed(queries);
        var perQuery = new ArrayList<List<UUID>>();
        for (int i = 0; i < queries.size(); i++) {
            // VECTOR và KEYWORD giữ lại để đo riêng từng cách, người dùng thật dùng HYBRID
            var rankings = new ArrayList<List<UUID>>();
            // vector hiểu nghĩa ("uống rượu" ra "nồng độ cồn"), từ khóa bắt đúng chữ và chữ không dấu
            if (mode != SearchMode.KEYWORD) {
                rankings.add(search.searchByVector(vectors.get(i), subject, CANDIDATES));
            }
            if (mode != SearchMode.VECTOR) {
                rankings.add(search.searchByKeyword(queries.get(i), subject, CANDIDATES));
            }
            perQuery.add(RankFusion.fuse(rankings, limit));
        }
        // lấy mức phạt từ MySQL vì đó là bản gốc, index chỉ là bản sao để tìm
        return repository.findDetails(RankFusion.interleave(perQuery, limit));
    }

    @Override
    public String rewrite(String question) {
        try {
            var rewritten = rewriter.rewrite(question).strip();
            log.info("Query rewrite: {} chars to {} chars", question.length(), rewritten.length());
            return rewritten.isEmpty() || rewritten.length() > MAX_QUERY ? question : rewritten;
        } catch (ServiceUnavailableException e) {
            // bước này chỉ để tìm tốt hơn, hỏng thì vẫn tìm được bằng câu gốc
            log.warn("Query rewrite failed, using the original question: {}", e.errorCode().code());
            return question;
        }
    }
}
