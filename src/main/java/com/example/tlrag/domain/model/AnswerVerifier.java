package com.example.tlrag.domain.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Kiểm tra câu trả lời bằng code thay vì tin model: trích dẫn phải có thật, số
 * tiền và số điểm trừ phải có trong chính các đoạn được trích, căn cứ do code tự ghi. Không bắt được lỗi
 * diễn đạt sai ý.
 */
public final class AnswerVerifier {

    // 4.000.000
    private static final Pattern MONEY = Pattern.compile("\\d{1,3}(?:\\.\\d{3})+");
    // "4 triệu": prompt cấm viết kiểu này vì không so khớp được
    private static final Pattern SHORT_MONEY = Pattern.compile("\\d\\s*(?:triệu|nghìn|ngàn|tr|k)(?!\\p{L})");
    // "04 điểm" nhưng không phải "khoản 7 điểm c"
    private static final Pattern POINTS = Pattern.compile("(\\d{1,2}) điểm(?!\\s+[a-zđ](?!\\p{L}))");

    // "điểm c khoản 7 Điều 7" hoặc "khoản 8 Điều 6"
    private static final Pattern CITATION =
            Pattern.compile("(?:điểm [a-zđ] )?khoản \\d+[a-zđ]? điều \\d+");

    private AnswerVerifier() {
    }

    public static LawAnswer verify(ModelAnswer model, List<LawDetail> sources) {
        // phần này không được kiểm tra nguồn nên không cho mang theo số tiền hay căn cứ nào
        var understood = model.understood() == null || model.understood().isBlank()
                || MONEY.matcher(model.understood()).find() || SHORT_MONEY.matcher(model.understood()).find()
                || CITATION.matcher(model.understood().toLowerCase(Locale.ROOT)).find()
                        ? null
                        : model.understood().strip();
        if (!model.found()) {
            return new LawAnswer(LawAnswer.Status.NOT_FOUND, understood, null, List.of());
        }
        if (model.parts().isEmpty()) {
            return unverified(understood);
        }
        var lines = new ArrayList<String>();
        var citations = new LinkedHashSet<LawDetail>();
        for (var part : model.parts()) {
            if (part.text().isBlank() || part.sources().isEmpty()
                    || part.sources().stream().anyMatch(number -> number < 1 || number > sources.size())) {
                return unverified(understood);
            }
            var cited = part.sources().stream().distinct().map(number -> sources.get(number - 1)).toList();
            // một phần dẫn nguồn của hai loại xe thì không biết số tiền nào của xe nào
            boolean oneVehicle = cited.stream().map(LawDetail::subjects).distinct().count() == 1;
            if (!oneVehicle || !numbersMatch(part.text(), cited) || !citationsMatch(part.text(), cited)) {
                return unverified(understood);
            }
            // tên xe và căn cứ do code ghi theo nguồn: model từng đọc "khoản 1a" thành "điểm a khoản 1"
            var label = Vehicle.in(cited.getFirst().subjects()).map(vehicle -> vehicle.label() + ": ").orElse("");
            var basis = cited.stream().map(LawDetail::citation).collect(Collectors.joining("; "));
            lines.add(label + part.text().strip().replaceAll("[.;]+$", "") + ". Căn cứ: " + basis + ".");
            citations.addAll(cited);
        }
        return new LawAnswer(LawAnswer.Status.ANSWERED, understood, String.join("\n", lines), List.copyOf(citations));
    }

    /** Prompt đã cấm model tự ghi căn cứ; nếu vẫn ghi thì phải đúng với nguồn của phần đó. */
    private static boolean citationsMatch(String text, List<LawDetail> cited) {
        var allowed = cited.stream().map(detail -> detail.citation().toLowerCase(Locale.ROOT)).toList();
        return CITATION.matcher(text.toLowerCase(Locale.ROOT)).results().allMatch(m -> allowed.contains(m.group()));
    }

    private static boolean numbersMatch(String answer, List<LawDetail> cited) {
        if (SHORT_MONEY.matcher(answer).find()) {
            return false;
        }
        var penalties = cited.stream().map(LawDetail::penalty).filter(Objects::nonNull).toList();
        Set<String> money = penalties.stream()
                .flatMap(p -> Stream.of(p.fineMin(), p.fineMax()))
                .filter(Objects::nonNull)
                .map(LawPrompt::money)
                .collect(Collectors.toSet());
        Set<Integer> points = penalties.stream()
                .map(Penalty::pointsDeducted)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return MONEY.matcher(answer).results().allMatch(m -> money.contains(m.group()))
                && POINTS.matcher(answer).results().allMatch(m -> points.contains(Integer.valueOf(m.group(1))));
    }

    private static LawAnswer unverified(String understood) {
        return new LawAnswer(LawAnswer.Status.UNVERIFIED, understood, null, List.of());
    }
}
