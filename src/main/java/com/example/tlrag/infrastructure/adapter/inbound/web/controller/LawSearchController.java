package com.example.tlrag.infrastructure.adapter.inbound.web.controller;

import com.example.tlrag.application.port.inbound.LawSearchUseCase;
import com.example.tlrag.domain.model.SearchMode;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.response.LawSearchResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/v1/law")
@RequiredArgsConstructor
public class LawSearchController {

    private final LawSearchUseCase lawSearch;

    @GetMapping("/search")
    List<LawSearchResponse> search(
            @RequestParam @NotBlank @Size(max = 500) String q,
            @RequestParam(required = false) String subject,
            @RequestParam(defaultValue = "HYBRID") SearchMode mode,
            // tốn một lượt gọi DeepSeek nên mặc định tắt
            @RequestParam(defaultValue = "false") boolean rewrite,
            @RequestParam(defaultValue = "5") @Min(1) @Max(20) int limit) {
        var queries = rewrite ? Stream.of(lawSearch.rewrite(q), q).distinct().toList() : List.of(q);
        return lawSearch.search(queries, subject, mode, limit).stream().map(LawSearchResponse::from).toList();
    }
}
