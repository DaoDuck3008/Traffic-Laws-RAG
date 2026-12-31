package com.example.tlrag.application.port.inbound;

import com.example.tlrag.domain.model.LawAmendment;

import java.time.LocalDate;
import java.util.List;

public interface LawAmendmentUseCase {

    /** Trả về số đoạn được sửa; chỗ đã áp dụng rồi thì bỏ qua. */
    int apply(String documentCode, String amendedBy, LocalDate effectiveFrom, List<LawAmendment> amendments);
}
