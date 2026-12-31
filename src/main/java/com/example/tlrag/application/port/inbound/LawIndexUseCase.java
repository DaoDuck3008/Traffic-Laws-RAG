package com.example.tlrag.application.port.inbound;

public interface LawIndexUseCase {

    /** Dựng lại index tìm kiếm từ MySQL, trả về số đoạn đã đánh index. */
    int rebuildIndex();
}
