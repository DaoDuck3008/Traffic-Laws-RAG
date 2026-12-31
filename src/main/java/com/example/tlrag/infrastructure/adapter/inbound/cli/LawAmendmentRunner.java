package com.example.tlrag.infrastructure.adapter.inbound.cli;

import com.example.tlrag.application.port.inbound.LawAmendmentUseCase;
import com.example.tlrag.domain.model.LawAmendment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Slf4j
@Component
// sau khi nạp luật gốc, trước khi sinh cách hỏi và đánh index
@Order(2)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.law-amendment.enabled", havingValue = "true")
class LawAmendmentRunner implements ApplicationRunner {

    private final LawAmendmentUseCase lawAmendment;

    @Override
    public void run(ApplicationArguments args) throws IOException {
        var amendments = new ClassPathResource("data/nd238-dieu7.tsv").getContentAsString(StandardCharsets.UTF_8)
                .lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(LawAmendment::parse)
                .toList();
        int changed = lawAmendment.apply("168/2024/NĐ-CP", "238/2026/NĐ-CP", LocalDate.of(2026, 8, 15), amendments);
        log.info("Law amendment: changed {} chunks", changed);
    }
}
