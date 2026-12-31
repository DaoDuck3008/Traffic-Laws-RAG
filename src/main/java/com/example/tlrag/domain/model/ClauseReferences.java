package com.example.tlrag.domain.model;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Có khoản chỉ ghi "hành vi quy định tại khoản 12 mà gây tai nạn", đọc riêng thì không
 * biết là hành vi gì và tìm cũng không ra. Class này chép hành vi của khoản được dẫn vào.
 */
public final class ClauseReferences {

    // chỉ nhận dạng câu "tại khoản N Điều này mà ...", không đụng tới các câu "trừ hành vi ..."
    private static final Pattern REFERENCE =
            Pattern.compile("thực hiện hành vi vi phạm quy định tại khoản (\\d+[a-zđ]?) Điều này mà ");
    private static final String BEHAVIOR = "thực hiện hành vi ";

    private ClauseReferences() {
    }

    public static List<LawChunk> resolve(List<LawChunk> chunks) {
        return chunks.stream().map(chunk -> {
            var reference = REFERENCE.matcher(chunk.content());
            return reference.find()
                    ? chunk.withReferenced("Hành vi quy định tại khoản " + reference.group(1) + " là: "
                            + behavior(chunks, reference.group(1)))
                    : chunk;
        }).toList();
    }

    // bỏ phần tiền phạt của khoản được dẫn, nếu không đoạn này sẽ có hai mức phạt khác nhau
    private static String behavior(List<LawChunk> chunks, String clause) {
        return chunks.stream()
                .filter(chunk -> chunk.clause().equals(clause) && chunk.point() == null)
                .map(LawChunk::content)
                .filter(content -> content.contains(BEHAVIOR))
                .map(content -> content.substring(content.indexOf(BEHAVIOR) + BEHAVIOR.length()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Không đọc được hành vi ở khoản " + clause));
    }
}
