package com.example.tlrag.application.service;

import com.example.tlrag.application.exception.ServiceUnavailableException;
import com.example.tlrag.application.port.inbound.LawSearchUseCase;
import com.example.tlrag.application.port.outbound.EmbeddingPort;
import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.application.port.outbound.LawSearchPort;
import com.example.tlrag.application.port.outbound.QueryRewritePort;
import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.RankFusion;
import com.example.tlrag.domain.model.RetrievedLaw;
import com.example.tlrag.domain.model.RewrittenQuery;
import com.example.tlrag.domain.model.SearchMode;
import com.example.tlrag.domain.model.Vehicle;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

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
    public List<LawDetail> search(String query, String subject, SearchMode mode, int limit) {
        return repository.findDetails(rank(List.of(query), subject, mode, limit));
    }

    @Override
    public RetrievedLaw retrieve(String question, String subject, int limit) {
        var rewritten = rewrite(question);
        var asked = subject == null || subject.isBlank() ? rewritten.subject() : subject;
        // đối tượng chưa có dữ liệu thì dừng ở đây, đừng đưa luật của xe khác cho model
        if (RewrittenQuery.OTHER.equals(asked)) {
            return new RetrievedLaw(rewritten.text(), List.of());
        }
        // giữ cả câu gốc: lỡ viết lại sai ý thì câu gốc vẫn kéo được đoạn đúng về
        var queries = Stream.of(rewritten.text(), question).distinct().toList();
        // tìm chung cả hai loại xe thì loại này có thể chiếm hết chỗ của loại kia, vì lời văn
        // gần như giống nhau; tìm riêng thì loại nào cũng có mặt
        var subjects = asked != null ? List.of(asked) : Arrays.stream(Vehicle.values()).map(Vehicle::name).toList();
        var ids = subjects.stream()
                .flatMap(vehicle -> rank(queries, vehicle, SearchMode.HYBRID, limit).stream())
                .distinct()
                .toList();
        // lấy mức phạt từ MySQL vì đó là bản gốc, index chỉ là bản sao để tìm
        return new RetrievedLaw(rewritten.text(), repository.findDetails(ids));
    }

    private List<UUID> rank(List<String> queries, String subject, SearchMode mode, int limit) {
        // câu hỏi phải dùng đúng model đã tạo vector cho các đoạn, khác model thì so sánh vô nghĩa
        var vectors = mode == SearchMode.KEYWORD ? List.<List<Float>>of() : embed(queries, mode);
        var perQuery = new ArrayList<List<UUID>>();
        for (int i = 0; i < queries.size(); i++) {
            // VECTOR và KEYWORD giữ lại để đo riêng từng cách, người dùng thật dùng HYBRID
            var rankings = new ArrayList<List<UUID>>();
            // vector hiểu nghĩa ("uống rượu" ra "nồng độ cồn"), từ khóa bắt đúng chữ và chữ không dấu
            if (!vectors.isEmpty()) {
                rankings.add(search.searchByVector(vectors.get(i), subject, CANDIDATES));
            }
            if (mode != SearchMode.VECTOR) {
                rankings.add(search.searchByKeyword(queries.get(i), subject, CANDIDATES));
            }
            perQuery.add(RankFusion.fuse(rankings, limit));
        }
        return RankFusion.interleave(perQuery, limit);
    }

    private List<List<Float>> embed(List<String> queries, SearchMode mode) {
        try {
            return embedding.embed(queries);
        } catch (ServiceUnavailableException e) {
            if (mode == SearchMode.VECTOR) {
                throw e;
            }
            // Ollama tắt thì tìm bằng từ khóa: kém hơn nhưng vẫn dùng được
            log.warn("Embedding unavailable, searching by keyword only: {}", e.getMessage());
            return List.of();
        }
    }

    private RewrittenQuery rewrite(String question) {
        try {
            var rewritten = rewriter.rewrite(question);
            var text = rewritten.text().strip();
            // giá trị lạ thì coi như không nêu loại xe: tìm cả hai còn hơn lọc nhầm
            var subject = RewrittenQuery.OTHER.equals(rewritten.subject())
                    || Vehicle.of(rewritten.subject()).isPresent() ? rewritten.subject() : null;
            log.info("Query rewrite: {} chars to {} chars, vehicle={}", question.length(), text.length(), subject);
            return new RewrittenQuery(text.isEmpty() || text.length() > MAX_QUERY ? question : text, subject);
        } catch (ServiceUnavailableException e) {
            // bước này chỉ để tìm tốt hơn, hỏng thì vẫn tìm được bằng câu gốc
            log.warn("Query rewrite failed, using the original question: {}", e.errorCode().code());
            return new RewrittenQuery(question, null);
        }
    }
}
