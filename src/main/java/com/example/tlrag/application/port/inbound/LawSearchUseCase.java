package com.example.tlrag.application.port.inbound;

import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.SearchMode;

import java.util.List;

public interface LawSearchUseCase {

    /**
     * queries là các cách nói khác nhau của cùng một câu hỏi, kết quả lấy
     * xen kẽ, câu đứng trước được ưu tiên.
     */
    List<LawDetail> search(List<String> queries, String subject, SearchMode mode, int limit);

    /** Viết lại câu hỏi cho dễ tìm; không viết lại được thì trả về câu gốc. */
    String rewrite(String question);
}
