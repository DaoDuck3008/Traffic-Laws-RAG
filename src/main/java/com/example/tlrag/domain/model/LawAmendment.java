package com.example.tlrag.domain.model;

/** Một chỗ "bổ sung cụm từ ... vào sau cụm từ ..." của văn bản sửa đổi. */
public record LawAmendment(String citation, String after, String addition) {

    /** Dòng trong file dữ liệu: vị trí, cụm từ có sẵn, nội dung thêm, cách nhau bằng tab. */
    public static LawAmendment parse(String line) {
        var parts = line.strip().split("\t");
        if (parts.length != 3) {
            throw new IllegalStateException("Dòng sửa đổi không đủ 3 cột: " + line);
        }
        return new LawAmendment(parts[0], parts[1], parts[2]);
    }

    public String applyTo(String content) {
        int at = content.indexOf(after);
        // không thấy hoặc thấy nhiều hơn một chỗ thì không biết chèn vào đâu, dừng còn hơn sửa sai luật
        if (at < 0 || content.indexOf(after, at + 1) >= 0) {
            throw new IllegalStateException("Không xác định được chỗ sửa ở " + citation);
        }
        int end = at + after.length();
        return content.substring(0, end) + " " + addition + content.substring(end);
    }
}
