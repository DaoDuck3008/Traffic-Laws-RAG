package com.example.tlrag.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Một hành vi bị phạt nằm rải ở hai chỗ: tiền phạt ở câu dẫn của khoản, còn trừ điểm,
 * tước bằng ở khoản cuối điều dưới dạng tham chiếu "điểm x khoản y". Class này gom lại.
 */
public final class PenaltyExtractor {

    private static final Pattern FINE =
            Pattern.compile("Phạt tiền từ ([\\d.]+) đồng đến ([\\d.]+) đồng");
    // phần nằm giữa "quy định tại" và "Điều này" là danh sách tham chiếu
    private static final Pattern REFERENCES = Pattern.compile("quy định tại (.+?) Điều này");
    // một nhóm = 0 hay nhiều "điểm x," rồi đến "khoản N"
    private static final Pattern GROUP =
            Pattern.compile("((?:điểm [a-zđ],?\\s*)*)khoản (\\d+(?:[a-zđ](?!\\p{L}))?)");
    // (?!\p{L}): sau chữ cái không được là chữ cái nữa
    private static final Pattern POINT_REF = Pattern.compile("điểm ([a-zđ])(?!\\p{L})");
    private static final Pattern POINTS = Pattern.compile("bị trừ điểm giấy phép lái xe (\\d+) điểm");
    private static final Pattern SUSPEND = Pattern.compile("từ (\\d+) tháng đến (\\d+) tháng");
    private static final Pattern CONFISCATE = Pattern.compile("còn bị (tịch thu [^;.]+)");

    // hai lượt: lượt 1 tạo tiền phạt cho mọi đoạn vi phạm, lượt 2 mới gắn thêm hình phạt,
    // vì khoản 12, 13 trỏ ngược về các đoạn phải có sẵn
    public List<LawEntry> extract(List<LawChunk> chunks) {
        var entries = new ArrayList<>(chunks.stream()
                .map(chunk -> new LawEntry(chunk, chunk.supplementary() ? null : base(chunk)))
                .toList());
        for (var chunk : chunks) {
            if (chunk.supplementary()) {
                apply(chunk, entries);
            }
        }
        return entries;
    }

    /** Lượt 1: tiền phạt ghi ở câu dẫn của khoản nên mọi điểm trong khoản dùng chung. */
    private Penalty base(LawChunk chunk) {
        var fine = FINE.matcher(chunk.clauseText());
        boolean fined = fine.find();
        // hai loại khoản không có tiền phạt
        String extra = Stream.of("Tịch thu phương tiện", "Phạt cảnh cáo")
                .filter(chunk.clauseText()::startsWith).findFirst().orElse(null);
        return new Penalty(fined ? money(fine.group(1)) : null, fined ? money(fine.group(2)) : null,
                null, null, null, extra);
    }

    /** Đọc "điểm a, điểm b khoản 3; khoản 5" rồi gắn hình phạt vào đúng các đoạn đó. */
    private void apply(LawChunk source, List<LawEntry> entries) {
        String text = source.content();
        var references = REFERENCES.matcher(text);
        // không hiểu được thì dừng cả lần nạp, không lưu số liệu thiếu
        if (!references.find()) {
            throw new IllegalStateException("Không đọc được tham chiếu: " + source.citation());
        }
        // mỗi nhóm là "các điểm (nếu có) + một khoản", các nhóm cách nhau bằng ";" hoặc ","
        // ví dụ "điểm b khoản 7, điểm c khoản 9" ra hai nhóm: (b, 7) và (c, 9)
        var groups = GROUP.matcher(references.group(1));
        while (groups.find()) {
            String clause = groups.group(2);
            var points = POINT_REF.matcher(groups.group(1)).results().map(m -> m.group(1)).toList();
            if (points.isEmpty()) {
                // chỉ ghi "khoản 5": áp dụng cho mọi điểm của khoản đó
                update(entries, clause, null, text);
            } else {
                points.forEach(point -> update(entries, clause, point, text));
            }
        }
    }

    /** Tìm đoạn đúng khoản, đúng điểm (point = null là cả khoản) rồi gắn hình phạt. */
    private void update(List<LawEntry> entries, String clause, String point, String text) {
        boolean found = false;
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            var chunk = entry.chunk();
            // penalty null là đoạn bổ sung (khoản 12, 13), không gắn vào chúng
            if (entry.penalty() != null && chunk.clause().equals(clause)
                    && (point == null || point.equals(chunk.point()))) {
                entries.set(i, new LawEntry(chunk, merge(entry.penalty(), text)));
                found = true;
            }
        }
        // tham chiếu trỏ tới đoạn không tồn tại: thiếu dữ liệu hoặc tách sai
        if (!found) {
            throw new IllegalStateException("Không có đoạn: khoản " + clause + " điểm " + point);
        }
    }

    /**
     * Đọc loại hình phạt trong câu rồi ghép với cái đã có: một đoạn có thể vừa bị trừ điểm
     * vừa bị tước bằng từ hai câu khác nhau. Penalty là record bất biến nên phải tạo cái mới.
     */
    private Penalty merge(Penalty old, String text) {
        var points = POINTS.matcher(text);
        var suspend = SUSPEND.matcher(text);
        var confiscate = CONFISCATE.matcher(text);
        boolean deducts = points.find(), suspends = suspend.find(), confiscates = confiscate.find();
        if (!deducts && !suspends && !confiscates) {
            throw new IllegalStateException("Không nhận ra hình phạt: " + text);
        }
        // hai mức trừ điểm khác nhau cho cùng một đoạn nghĩa là đã tách tham chiếu sai
        if (deducts && old.pointsDeducted() != null
                && old.pointsDeducted() != Integer.parseInt(points.group(1))) {
            throw new IllegalStateException("Một đoạn có hai mức trừ điểm: " + text);
        }
        return new Penalty(old.fineMin(), old.fineMax(),
                deducts ? Integer.valueOf(points.group(1)) : old.pointsDeducted(),
                suspends ? Integer.valueOf(suspend.group(1)) : old.suspendMinMonths(),
                suspends ? Integer.valueOf(suspend.group(2)) : old.suspendMaxMonths(),
                confiscates ? confiscate.group(1) : old.extraPenalty());
    }

    // "4.000.000" thành 4000000
    private static long money(String value) {
        return Long.parseLong(value.replace(".", ""));
    }
}
