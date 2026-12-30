package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.LawEntry;

import java.util.List;

public interface LawRepositoryPort {

    boolean existsArticle(String documentCode, int article);

    void save(LawDocument document, List<LawEntry> entries, List<String> subjects);
}
