package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.LawAmendmentUseCase;
import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.domain.model.LawAmendment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LawAmendmentService implements LawAmendmentUseCase {

    private final LawRepositoryPort repository;

    // một giao dịch: hoặc áp dụng đủ văn bản sửa đổi, hoặc không áp dụng gì
    @Override
    @Transactional
    public int apply(String documentCode, String amendedBy, LocalDate effectiveFrom, List<LawAmendment> amendments) {
        return (int) amendments.stream()
                .filter(amendment -> repository.amend(documentCode, amendedBy, effectiveFrom, amendment))
                .count();
    }
}
