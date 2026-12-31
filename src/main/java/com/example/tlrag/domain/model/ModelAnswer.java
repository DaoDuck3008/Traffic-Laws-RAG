package com.example.tlrag.domain.model;

import java.util.List;

/**
 * Câu trả lời thô của model, chưa được tin. sources là số thứ tự (từ 1) của các
 * đoạn model nói là đã dùng.
 */
public record ModelAnswer(boolean found, String answer, List<Integer> sources) {
}
