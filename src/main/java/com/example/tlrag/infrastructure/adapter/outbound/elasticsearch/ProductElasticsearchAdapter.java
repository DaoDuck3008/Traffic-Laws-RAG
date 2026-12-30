package com.example.tlrag.infrastructure.adapter.outbound.elasticsearch;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.VersionType;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.example.tlrag.application.pagination.PageQuery;
import com.example.tlrag.application.pagination.PageResult;
import com.example.tlrag.application.port.outbound.ProductSearchPort;
import com.example.tlrag.domain.model.Product;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

/**
 * Mục đích: lưu và tìm sản phẩm trong Elasticsearch.
 *
 * <ul>
 * <li>MySQL vẫn là nguồn dữ liệu chính, Elasticsearch chỉ là bản sao để tìm
 * kiếm.</li>
 * <li>Index được tạo ở lần ghi đầu tiên, nên app khởi động được khi chưa có
 * Elasticsearch.</li>
 * <li>Tìm không phân biệt dấu: "ban phim" ra "Bàn phím".</li>
 * </ul>
 */
@Slf4j
@Component
class ProductElasticsearchAdapter implements ProductSearchPort {

    private static final String ANALYZER = "folding";

    private final ElasticsearchClient client;
    private final String index;
    private volatile boolean indexReady;

    ProductElasticsearchAdapter(ElasticsearchClient client,
            @Value("${app.elasticsearch.product-index}") String index) {
        this.client = client;
        this.index = index;
    }

    @Override
    public void index(Product product) {
        try {
            createIndexIfMissing();
            client.index(request -> request.index(index)
                    .id(product.id().toString())
                    .version(product.version())
                    .versionType(VersionType.ExternalGte)
                    .document(ProductDocument.from(product)));
        } catch (ElasticsearchException e) {
            if (e.status() != 409) {
                throw e;
            }
            log.debug("Skip outdated version {} of product {}", product.version(), product.id());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Elasticsearch mặc định chỉ cho lấy tới kết quả thứ 10.000. */
    @Override
    public PageResult<Product> search(String keyword, PageQuery query) {
        try {
            var hits = client.search(request -> request.index(index)
                    .ignoreUnavailable(true)
                    .trackTotalHits(total -> total.enabled(true))
                    .from(query.page() * query.size())
                    .size(query.size())
                    .query(q -> q.bool(bool -> bool
                            .should(s -> s.match(match -> match.field("name").query(keyword)))
                            .should(s -> s.term(term -> term.field("sku").value(keyword)))
                            .minimumShouldMatch("1"))),
                    ProductDocument.class).hits();
            var items = hits.hits().stream().map(Hit::source).filter(Objects::nonNull)
                    .map(ProductDocument::toDomain).toList();
            long total = hits.total() == null ? 0 : hits.total().value();
            return new PageResult<>(items, query.page(), query.size(), total);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void createIndexIfMissing() throws IOException {
        if (indexReady) {
            return;
        }
        if (!client.indices().exists(request -> request.index(index)).value()) {
            try {
                client.indices().create(request -> request.index(index)
                        .settings(settings -> settings.analysis(analysis -> analysis
                                .analyzer(ANALYZER, analyzer -> analyzer.custom(custom -> custom
                                        .tokenizer("standard").filter("lowercase", "asciifolding")))))
                        .mappings(mapping -> mapping
                                .properties("name", p -> p.text(text -> text.analyzer(ANALYZER)))
                                .properties("sku", p -> p.keyword(keyword -> keyword))
                                .properties("price", p -> p.scaledFloat(price -> price.scalingFactor(100.0)))));
            } catch (ElasticsearchException e) {
                // instance khác vừa tạo xong
                if (!"resource_already_exists_exception".equals(e.error().type())) {
                    throw e;
                }
            }
        }
        indexReady = true;
    }
}
