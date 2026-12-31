package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.LawImportUseCase;
import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.domain.model.ClauseReferences;
import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.LawTextParser;
import com.example.tlrag.domain.model.PenaltyExtractor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
/** Điều phối việc nạp: cắt đoạn, tách hình phạt, lưu. Không tự chứa quy tắc đọc luật. */
public class LawImportService implements LawImportUseCase {

    private final LawRepositoryPort repository;

    @Override
    // một giao dịch: lỗi giữa chừng thì không còn lại nửa điều luật trong database
    @Transactional
    public int importArticle(LawDocument document, String text, List<String> subjects) {
        // bước 1: chữ thô thành danh sách đoạn
        var chunks = ClauseReferences.resolve(new LawTextParser().parse(text));
        // đã nạp điều này rồi thì bỏ qua, chạy lại không bị nhân đôi.
        // Đổi lại: sửa file .txt xong phải xóa dữ liệu cũ mới nạp lại được
        if (chunks.isEmpty() || repository.existsArticle(document.code(), chunks.getFirst().article())) {
            return 0;
        }
        // bước 2: thêm mức phạt cho từng đoạn
        var entries = new PenaltyExtractor().extract(chunks);
        // bước 3: lưu qua port, service không biết đó là MySQL hay gì khác
        repository.save(document, entries, subjects);
        return entries.size();
    }
}
