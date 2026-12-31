package com.example.tlrag.infrastructure.adapter.inbound.cli;

import com.example.tlrag.application.port.inbound.LawIndexUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
// chạy sau LawImportRunner khi bật cả hai cờ
@Order(4)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.law-index.enabled", havingValue = "true")
class LawIndexRunner implements ApplicationRunner {

    private final LawIndexUseCase lawIndex;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Law index: indexed {} chunks", lawIndex.rebuildIndex());
    }
}
