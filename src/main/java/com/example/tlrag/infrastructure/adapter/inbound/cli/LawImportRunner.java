package com.example.tlrag.infrastructure.adapter.inbound.cli;

import com.example.tlrag.application.port.inbound.LawImportUseCase;
import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.Vehicle;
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
import java.util.List;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.law-import.enabled", havingValue = "true")
class LawImportRunner implements ApplicationRunner {

    private final LawImportUseCase lawImport;

    @Override
    public void run(ApplicationArguments args) throws IOException {
        var decree = new LawDocument("168/2024/NĐ-CP",
                "Quy định xử phạt vi phạm hành chính về trật tự, an toàn giao thông trong lĩnh vực "
                        + "giao thông đường bộ; trừ điểm, phục hồi điểm giấy phép lái xe",
                LocalDate.of(2024, 12, 26), LocalDate.of(2025, 1, 1),
                "https://congbao.chinhphu.vn/van-ban/nghi-dinh-so-168-2024-nd-cp-43733.htm");
        importFile(decree, "nd168-dieu6.txt", Vehicle.O_TO);
        importFile(decree, "nd168-dieu7.txt", Vehicle.XE_MAY);
    }

    private void importFile(LawDocument document, String file, Vehicle vehicle) throws IOException {
        var text = new ClassPathResource("data/" + file).getContentAsString(StandardCharsets.UTF_8);
        int saved = lawImport.importArticle(document, text, List.of(vehicle.name()));
        log.info("Law import: {} saved {} chunks", file, saved);
    }
}
