package com.example.tlrag.domain.model;

/**
 * Một chỗ sửa của văn bản sửa đổi. target là cụm từ có sẵn trong luật, text là nội dung
 * mới; citation của THEM_KHOAN là điều nhận khoản mới.
 */
public record LawAmendment(Kind kind, String citation, String target, String text) {

    public enum Kind {
        /** Bổ sung cụm từ vào sau một cụm từ có sẵn. */
        THEM_SAU,
        /** Thay một cụm từ bằng cụm từ khác. */
        THAY_CUM,
        /** Thay toàn bộ nội dung một điểm. */
        THAY_DIEM,
        /** Thêm một khoản chưa có. */
        THEM_KHOAN
    }

    /** Dòng trong file dữ liệu, bốn cột cách nhau bằng tab. */
    public static LawAmendment parse(String line) {
        var parts = line.strip().split("\t");
        if (parts.length != 4) {
            throw new IllegalStateException("Dòng sửa đổi không đủ 4 cột: " + line);
        }
        return new LawAmendment(Kind.valueOf(parts[0]), parts[1], parts[2], parts[3]);
    }

    public String applyTo(String content) {
        return switch (kind) {
            case THEM_SAU -> replaceOnce(content, target + (text.startsWith(",") ? "" : " ") + text);
            case THAY_CUM -> replaceOnce(content, text);
            case THAY_DIEM -> text;
            case THEM_KHOAN -> throw new IllegalStateException("Khoản mới không có nội dung cũ để sửa: " + citation);
        };
    }

    private String replaceOnce(String content, String replacement) {
        int at = content.indexOf(target);
        // không thấy hoặc thấy nhiều hơn một chỗ thì không biết sửa ở đâu, dừng còn hơn sửa sai luật
        if (at < 0 || content.indexOf(target, at + 1) >= 0) {
            throw new IllegalStateException("Không xác định được chỗ sửa ở " + citation);
        }
        return content.substring(0, at) + replacement + content.substring(at + target.length());
    }
}
