package com.example.tlrag.infrastructure.adapter.outbound.elasticsearch;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Refresh;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import com.example.tlrag.application.port.outbound.LawSearchPort;
import com.example.tlrag.domain.model.SearchableChunk;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Elasticsearch vừa là vector database (trường embedding, kNN) vừa tìm từ khóa
 * (trường text,
 * BM25). Cấu trúc index nằm ở resources/elasticsearch/law-index.json.
 */
@Component
class LawElasticsearchAdapter implements LawSearchPort {

    // luật có hiệu lực theo ngày ở Việt Nam, không theo giờ UTC của máy chủ
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    private final ElasticsearchClient client;
    private final Clock clock;
    private final String index;

    LawElasticsearchAdapter(ElasticsearchClient client, Clock clock,
            @Value("${app.elasticsearch.law-index}") String index) {
        this.client = client;
        this.clock = clock;
        this.index = index;
    }

    @Override
    public void rebuild(List<SearchableChunk> chunks, List<List<Float>> vectors) {
        // mở file cấu hình law-index.json
        try (var mapping = new ClassPathResource("elasticsearch/law-index.json").getInputStream()) {
            // xóa index cũ. Với ignoreUnavailable thì chưa có thì kệ không báo lỗi
            client.indices().delete(d -> d.index(index).ignoreUnavailable(true));
            // tạo lại cấu trúc mới theo mapping
            client.indices().create(c -> c.index(index).withJson(mapping));
            if (chunks.isEmpty()) {
                return;
            }

            // Gom cả 65 đoạn vào 1 request bulk create 1 thể
            var response = client.bulk(bulk -> {
                for (int i = 0; i < chunks.size(); i++) {
                    var chunk = chunks.get(i);
                    var document = new LawIndexDocument(chunk.text(), vectors.get(i), chunk.subjects(),
                            chunk.effectiveFrom().toString(),
                            chunk.effectiveTo() == null ? null : chunk.effectiveTo().toString());
                    bulk.operations(op -> op.index(x -> x.index(index).id(chunk.id().toString()).document(document)));
                }
                // đánh index xong là tìm được ngay
                return bulk.refresh(Refresh.True);
            });
            // bulk vẫn trả về bình thường khi một vài đoạn lỗi, không kiểm tra thì index
            // thiếu mà không biết
            if (response.errors()) {
                throw new IllegalStateException("Đánh index lỗi: " + response.items().stream()
                        .filter(item -> item.error() != null)
                        .map(item -> item.error().reason())
                        .findFirst().orElse("không rõ"));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    /** Tìm theo nghĩa: các đoạn có vector gần vector câu hỏi nhất. */
    public List<UUID> searchByVector(List<Float> vector, String subject, int limit) {
        try {
            return ids(client.search(s -> s.index(index)
                    // kNN tìm gần đúng cho nhanh: numCandidates là số đoạn được xét, lớn hơn thì
                    // chính xác hơn
                    // nhưng chậm hơn. Hiện có 65 đoạn, 100 là xét gần như tất cả
                    .knn(k -> k.field("embedding").queryVector(vector).k(limit)
                            .numCandidates(Math.max(100, limit))
                            // lọc ngay trong lúc tìm: lọc sau thì có thể không còn đủ số đoạn cần trả
                            .filter(filters(subject)))
                    .size(limit)
                    .source(source -> source.fetch(false)), Void.class));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    /**
     * Tìm theo chữ: đoạn chứa nhiều từ của câu hỏi, từ càng hiếm càng nhiều điểm.
     */
    public List<UUID> searchByKeyword(String query, String subject, int limit) {
        try {
            return ids(client.search(s -> s.index(index)
                    .query(q -> q.bool(b -> b
                            // khớp đúng dấu được điểm cao hơn, bỏ dấu để người gõ không dấu vẫn tìm ra
                            .must(m -> m.multiMatch(mm -> mm.query(query).fields("text^2", "text.folded")))
                            // filter chỉ loại bớt đoạn, không cộng điểm liên quan như must
                            .filter(filters(subject))))
                    .size(limit)
                    .source(source -> source.fetch(false)), Void.class));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Chỉ lấy đoạn đang có hiệu lực, và đúng đối tượng nếu người hỏi nêu. */
    private List<Query> filters(String subject) {
        var today = LocalDate.now(clock.withZone(VIETNAM)).toString();
        var filters = new ArrayList<Query>();
        filters.add(Query.of(q -> q.range(r -> r.date(d -> d.field("effectiveFrom").lte(today)))));
        // "không phải đã hết hiệu lực", viết ngược vậy để giữ cả đoạn không có ngày hết
        // hiệu lực
        filters.add(Query
                .of(q -> q.bool(b -> b.mustNot(n -> n.range(r -> r.date(d -> d.field("effectiveTo").lt(today)))))));
        if (subject != null && !subject.isBlank()) {
            filters.add(Query.of(q -> q.term(t -> t.field("subjects").value(subject))));
        }
        return filters;
    }

    private static List<UUID> ids(SearchResponse<Void> response) {
        return response.hits().hits().stream().map(hit -> UUID.fromString(hit.id())).toList();
    }

    private record LawIndexDocument(String text, List<Float> embedding, List<String> subjects,
            String effectiveFrom, String effectiveTo) {
    }
}
