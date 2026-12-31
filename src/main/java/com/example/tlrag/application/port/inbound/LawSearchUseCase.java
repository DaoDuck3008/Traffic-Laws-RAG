package com.example.tlrag.application.port.inbound;

import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.RetrievedLaw;
import com.example.tlrag.domain.model.SearchMode;

import java.util.List;

public interface LawSearchUseCase {

    /** Tìm thô bằng đúng câu được đưa, dùng để đo từng cách tìm. subject null là không lọc. */
    List<LawDetail> search(String query, String subject, SearchMode mode, int limit);

    /**
     * Tìm đầy đủ như khi trả lời: viết lại câu hỏi, nhận loại xe. Người hỏi không nêu loại
     * xe thì tìm riêng cho từng loại, mỗi loại tối đa limit đoạn.
     */
    RetrievedLaw retrieve(String question, String subject, int limit);
}
