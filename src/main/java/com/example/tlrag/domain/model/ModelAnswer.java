package com.example.tlrag.domain.model;

import java.util.List;

/**
 * Câu trả lời thô của model, chưa được tin. understood là cách model hiểu câu hỏi.
 */
public record ModelAnswer(boolean found, String understood, List<Part> parts) {

    /**
     * Mỗi phần nói về một loại xe và có nguồn riêng, để số tiền của xe này không lọt sang
     * xe kia. sources là số thứ tự (từ 1) của các đoạn đã dùng.
     */
    public record Part(String text, List<Integer> sources) {
    }
}
