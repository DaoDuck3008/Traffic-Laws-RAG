package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.SearchableChunk;

import java.util.List;
import java.util.UUID;

public interface LawSearchPort {

    /** Xóa index cũ và dựng lại; vectors cùng thứ tự với chunks. */
    void rebuild(List<SearchableChunk> chunks, List<List<Float>> vectors);

    /** subject null là không lọc đối tượng. Kết quả xếp từ liên quan nhất. */
    List<UUID> searchByVector(List<Float> vector, String subject, int limit);

    List<UUID> searchByKeyword(String query, String subject, int limit);
}
