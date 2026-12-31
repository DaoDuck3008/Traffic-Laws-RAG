package com.example.tlrag.application.port.outbound;

import java.util.List;

public interface EmbeddingPort {

    /** Trả về một vector cho mỗi đoạn chữ, cùng thứ tự. */
    List<List<Float>> embed(List<String> texts);
}
