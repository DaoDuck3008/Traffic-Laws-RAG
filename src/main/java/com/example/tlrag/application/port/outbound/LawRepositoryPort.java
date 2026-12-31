package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.LawAmendment;
import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.LawEntry;
import com.example.tlrag.domain.model.SearchableChunk;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface LawRepositoryPort {

    boolean existsArticle(String documentCode, int article);

    void save(LawDocument document, List<LawEntry> entries, List<String> subjects);

    /** Chỉ đoạn mô tả hành vi vi phạm, không gồm đoạn bổ sung. */
    List<SearchableChunk> findSearchable();

    /**
     * Đóng hiệu lực bản hiện hành của đoạn và thêm bản mới, giữ nguyên mức phạt. Trả về
     * false nếu sửa đổi này đã được áp dụng.
     */
    boolean amend(String documentCode, String amendedBy, LocalDate effectiveFrom, LawAmendment amendment);

    /** Dòng "Điều 6. ..." đầy đủ của điều, articleCitation dạng "Điều 6". */
    String findArticleHeading(String documentCode, String articleCitation);

    /** Thêm các đoạn mới vào một điều đã có, trả về false nếu đã thêm rồi. */
    boolean addChunks(String documentCode, String amendedBy, LocalDate effectiveFrom, List<LawEntry> entries);

    void saveQuestions(UUID chunkId, List<String> questions);

    /** Giữ đúng thứ tự của ids. */
    List<LawDetail> findDetails(List<UUID> ids);
}
