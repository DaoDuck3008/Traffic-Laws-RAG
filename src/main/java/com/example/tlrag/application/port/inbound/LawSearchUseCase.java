package com.example.tlrag.application.port.inbound;

import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.SearchMode;

import java.util.List;

public interface LawSearchUseCase {

    List<LawDetail> search(String query, String subject, SearchMode mode, int limit);
}
