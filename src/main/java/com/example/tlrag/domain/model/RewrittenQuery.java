package com.example.tlrag.domain.model;

/**
 * Câu hỏi đã viết lại. subject là loại xe người hỏi nêu rõ: tên trong Vehicle, null nếu
 * không nêu, hoặc OTHER nếu là đối tượng chưa có dữ liệu (xe đạp, người đi bộ...).
 */
public record RewrittenQuery(String text, String subject) {

    public static final String OTHER = "KHAC";
}
