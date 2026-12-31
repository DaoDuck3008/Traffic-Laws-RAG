package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.LawEntry;
import com.example.tlrag.domain.model.SearchableChunk;

import java.util.List;
import java.util.UUID;

public interface LawRepositoryPort {

    boolean existsArticle(String documentCode, int article);

    void save(LawDocument document, List<LawEntry> entries, List<String> subjects);

    /** Chỉ đoạn mô tả hành vi vi phạm, không gồm đoạn bổ sung. */
    List<SearchableChunk> findSearchable();

    void saveQuestions(UUID chunkId, List<String> questions);

    /** Giữ đúng thứ tự của ids. */
    List<LawDetail> findDetails(List<UUID> ids);
}
