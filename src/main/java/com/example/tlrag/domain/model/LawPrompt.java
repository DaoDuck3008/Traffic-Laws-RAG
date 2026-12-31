package com.example.tlrag.domain.model;

import java.util.List;
import java.util.Locale;

/** Ghép câu hỏi và các đoạn luật thành tin nhắn gửi model. */
public final class LawPrompt {

    private LawPrompt() {
    }

    public static String build(String question, String rewritten, List<LawDetail> sources) {
        var prompt = new StringBuilder("CÁC ĐOẠN LUẬT\n");
        for (int i = 0; i < sources.size(); i++) {
            var source = sources.get(i);
            // đánh số để model trích dẫn bằng số, code dễ kiểm tra hơn là so chữ
            prompt.append("\n[").append(i + 1).append("] ").append(source.citation()).append('\n')
                    .append(Vehicle.in(source.subjects()).map(v -> "Loại xe: " + v.label() + "\n").orElse(""))
                    .append(source.context()).append('\n')
                    .append("Hành vi: ").append(source.content()).append('\n')
                    .append(describe(source.penalty()));
        }
        prompt.append("\nCÂU HỎI\n").append(question);
        if (!rewritten.equals(question)) {
            // giúp model nối tiếng lóng với lời văn trong luật
            prompt.append("\n\nCÁCH HIỂU CÂU HỎI (do máy viết lại, có thể sai)\n").append(rewritten);
        }
        return prompt.toString();
    }

    // trừ điểm, tước bằng nằm ở khoản khác nên không có trong nguyên văn, phải ghi thêm
    private static String describe(Penalty penalty) {
        if (penalty == null) {
            return "";
        }
        var text = new StringBuilder();
        if (penalty.fineMin() != null) {
            text.append("Phạt tiền: ").append(money(penalty.fineMin())).append(" đến ")
                    .append(money(penalty.fineMax())).append(" đồng\n");
        }
        if (penalty.pointsDeducted() != null) {
            text.append("Trừ điểm giấy phép lái xe: ").append(penalty.pointsDeducted()).append(" điểm\n");
        }
        if (penalty.suspendMinMonths() != null) {
            text.append("Tước giấy phép lái xe: ").append(penalty.suspendMinMonths()).append(" đến ")
                    .append(penalty.suspendMaxMonths()).append(" tháng\n");
        }
        if (penalty.extraPenalty() != null) {
            text.append("Hình phạt khác: ").append(penalty.extraPenalty()).append('\n');
        }
        return text.toString();
    }

    static String money(long value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', '.');
    }
}
