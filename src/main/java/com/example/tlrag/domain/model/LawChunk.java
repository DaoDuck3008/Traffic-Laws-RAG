package com.example.tlrag.domain.model;

public record LawChunk(int article, String articleTitle, int clause, String clauseText,
        String point, String pointText) {

    public String citation() {
        String clausePart = "khoản " + clause + " Điều " + article;
        return point == null ? "Khoản " + clause + " Điều " + article : "Điểm " + point + " " + clausePart;
    }

    public String content() {
        return point == null ? clauseText : pointText;
    }

    public String context() {
        String header = "Điều " + article + ". " + articleTitle;
        return point == null ? header : header + "\nKhoản " + clause + ". " + clauseText;
    }

    /** Khoản 12, 13 chỉ ghi hình phạt đi kèm, không mô tả hành vi. */
    public boolean supplementary() {
        return clauseText.startsWith("Ngoài việc");
    }
}
