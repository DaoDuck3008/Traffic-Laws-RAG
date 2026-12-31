package com.example.tlrag.infrastructure.adapter.inbound.web.dto.response;

import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.Penalty;

public record LawSearchResponse(String citation, String context, String content, String amendedBy,
        Penalty penalty) {

    public static LawSearchResponse from(LawDetail detail) {
        return new LawSearchResponse(detail.citation(), detail.context(), detail.content(),
                detail.amendedBy(), detail.penalty());
    }
}
