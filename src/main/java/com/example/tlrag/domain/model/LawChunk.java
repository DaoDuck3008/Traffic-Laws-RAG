package com.example.tlrag.domain.model;

public record LawChunk(int article, String articleTitle, String clause, String clauseText,
        String point, String pointText, String referenced) {

    public LawChunk(int article, String articleTitle, String clause, String clauseText,
            String point, String pointText) {
        this(article, articleTitle, clause, clauseText, point, pointText, null);
    }

    /** Kèm nội dung của khoản được dẫn chiếu, xem ClauseReferences. */
    public LawChunk withReferenced(String text) {
        return new LawChunk(article, articleTitle, clause, clauseText, point, pointText, text);
    }

    public String citation() {
        String clausePart = "khoản " + clause + " Điều " + article;
        return point == null ? "Khoản " + clause + " Điều " + article : "Điểm " + point + " " + clausePart;
    }

    public String content() {
        return point == null ? clauseText : pointText;
    }

    public String context() {
        String header = "Điều " + article + ". " + articleTitle;
        String own = point == null ? header : header + "\nKhoản " + clause + ". " + clauseText;
        return referenced == null ? own : own + "\n" + referenced;
    }

    /** Khoản 12, 13 chỉ ghi hình phạt đi kèm, không mô tả hành vi. */
    public boolean supplementary() {
        return clauseText.startsWith("Ngoài việc");
    }
}
