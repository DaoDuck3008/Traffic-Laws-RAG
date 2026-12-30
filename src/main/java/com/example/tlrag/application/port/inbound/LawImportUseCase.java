package com.example.tlrag.application.port.inbound;

import com.example.tlrag.domain.model.LawDocument;

import java.util.List;

public interface LawImportUseCase {

    /** Trả về số đoạn đã lưu, 0 nếu điều này đã được nạp. */
    int importArticle(LawDocument document, String text, List<String> subjects);
}
