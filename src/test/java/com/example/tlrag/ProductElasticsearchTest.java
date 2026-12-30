package com.example.tlrag;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.example.tlrag.application.pagination.PageQuery;
import com.example.tlrag.application.port.outbound.ProductSearchPort;
import com.example.tlrag.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.elasticsearch.ElasticsearchContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductElasticsearchTest extends AbstractIntegrationTest {

    @ServiceConnection
    static final ElasticsearchContainer ELASTICSEARCH = new ElasticsearchContainer(
            "docker.elastic.co/elasticsearch/elasticsearch:9.5.7")
            .withEnv("xpack.security.enabled", "false")
            .withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m");

    static {
        ELASTICSEARCH.start();
    }

    @Autowired
    ProductSearchPort productSearch;

    @Autowired
    ElasticsearchClient client;

    @Test
    void finds_by_name_without_accents_and_by_sku() throws Exception {
        var id = UUID.randomUUID();
        var time = Instant.parse("2026-01-02T03:04:05.123456Z");
        var page = new PageQuery(0, 10);
        var product = new Product(id, "SKU-" + id, "Bàn phím cơ", new BigDecimal("2.50"), 0L, time, time);

        productSearch.index(product);
        client.indices().refresh(request -> request.index("products"));

        assertThat(productSearch.search("ban phim", page).items()).contains(product);
        assertThat(productSearch.search(product.sku(), page).items()).containsExactly(product);
        assertThat(productSearch.search("khongtontai", page).totalItems()).isZero();
    }
}
