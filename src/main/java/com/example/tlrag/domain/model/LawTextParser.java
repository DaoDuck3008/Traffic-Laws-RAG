package com.example.tlrag.domain.model;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cắt văn bản thô thành các đoạn, mỗi điểm một đoạn. Đọc từ trên xuống, từng dòng,
 * và luôn nhớ "đang ở điều nào, khoản nào" để gắn thông tin cha vào mỗi điểm.
 */
public final class LawTextParser {

    // ba kiểu dòng hợp lệ: "Điều 7. ...", "1. ..." hoặc "1a. ...", "a) ..." (có cả chữ đ)
    private static final Pattern ARTICLE = Pattern.compile("Điều (\\d+)\\.\\s*(.+)");
    private static final Pattern CLAUSE = Pattern.compile("(\\d+[a-zđ]?)\\.\\s+(.+)");
    private static final Pattern POINT = Pattern.compile("([a-zđ])\\)\\s+(.+)");

    public List<LawChunk> parse(String text) {
        var chunks = new ArrayList<LawChunk>();
        // trạng thái "đang ở đâu"; clause null nghĩa là chưa vào khoản nào
        int article = 0;
        String clause = null;
        String title = "", clauseText = "";
        // khoản đang đọc đã có điểm nào chưa, để biết có phải lấy cả khoản làm một đoạn
        boolean hasPoint = false;
        // bỏ cả ký tự BOM mà Notepad hay thêm vào đầu file
        // NFC: cùng một chữ tiếng Việt có hai cách mã hóa, đưa về một dạng thì regex mới khớp.
        // \u00A0 là dấu cách không ngắt, hay dính theo khi chép từ Word, web
        var clean = Normalizer.normalize(text, Normalizer.Form.NFC)
                .replace("\uFEFF", "").replace('\u00A0', ' ');

        for (String line : clean.lines().map(String::strip).filter(l -> !l.isEmpty()).toList()) {
            Matcher a = ARTICLE.matcher(line), c = CLAUSE.matcher(line), p = POINT.matcher(line);
            // dòng là một điểm: tạo đoạn ngay, kèm điều và khoản đang nhớ
            if (p.matches() && clause != null) {
                chunks.add(new LawChunk(article, title, clause, clauseText, p.group(1), p.group(2)));
                hasPoint = true;
                continue;
            }
            // dòng lạ (thường do bị ngắt giữa câu): báo lỗi còn hơn âm thầm mất luật
            if (!a.matches() && !c.matches()) {
                throw new IllegalStateException("Dòng không nhận dạng được: " + line);
            }
            // sắp sang khoản hoặc điều mới: khoản cũ không có điểm thì chính nó là một đoạn
            if (clause != null && !hasPoint) {
                chunks.add(new LawChunk(article, title, clause, clauseText, null, null));
            }
            hasPoint = false;
            // cập nhật trạng thái; sang điều mới thì đếm khoản lại từ đầu
            if (a.matches()) {
                article = Integer.parseInt(a.group(1));
                title = a.group(2);
                clause = null;
            } else {
                clause = c.group(1);
                clauseText = c.group(2);
            }
        }
        // khoản cuối file không có dòng nào theo sau để kích hoạt, nên xử lý riêng
        if (clause != null && !hasPoint) {
            chunks.add(new LawChunk(article, title, clause, clauseText, null, null));
        }
        return chunks;
    }
}
