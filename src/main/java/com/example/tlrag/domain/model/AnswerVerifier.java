package com.example.tlrag.domain.model;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Kiểm tra câu trả lời bằng code thay vì tin model: trích dẫn phải có thật, số
 * tiền và số điểm trừ phải có trong chính các đoạn được trích. Không bắt được lỗi
 * diễn đạt sai ý.
 */
public final class AnswerVerifier {

    // 4.000.000
    private static final Pattern MONEY = Pattern.compile("\\d{1,3}(?:\\.\\d{3})+");
    // "4 triệu": prompt cấm viết kiểu này vì không so khớp được
    private static final Pattern SHORT_MONEY = Pattern.compile("\\d\\s*(?:triệu|nghìn|ngàn|tr|k)(?!\\p{L})");
    // "04 điểm" nhưng không phải "khoản 7 điểm c"
    private static final Pattern POINTS = Pattern.compile("(\\d{1,2}) điểm(?!\\s+[a-zđ](?!\\p{L}))");

    private AnswerVerifier() {
    }

    public static LawAnswer verify(ModelAnswer model, List<LawDetail> sources) {
        // phần này không được kiểm tra nguồn nên không cho mang theo số tiền nào
        var understood = model.understood() == null || model.understood().isBlank()
                || MONEY.matcher(model.understood()).find() || SHORT_MONEY.matcher(model.understood()).find()
                        ? null
                        : model.understood().strip();
        if (!model.found()) {
            return new LawAnswer(LawAnswer.Status.NOT_FOUND, understood, null, List.of());
        }
        if (model.answer() == null || model.answer().isBlank() || model.sources().isEmpty()
                || model.sources().stream().anyMatch(number -> number < 1 || number > sources.size())) {
            return unverified(understood);
        }
        var cited = model.sources().stream().distinct().map(number -> sources.get(number - 1)).toList();
        return numbersMatch(model.answer(), cited)
                ? new LawAnswer(LawAnswer.Status.ANSWERED, understood, model.answer(), cited)
                : unverified(understood);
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
