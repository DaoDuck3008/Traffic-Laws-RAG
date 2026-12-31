package com.example.tlrag.infrastructure.adapter.inbound.web.dto.response;

import com.example.tlrag.domain.model.LawAnswer;

import java.util.List;

/** citations kèm nguyên văn điều luật để người hỏi tự đối chiếu. */
public record LawAnswerResponse(LawAnswer.Status status, String answer, List<LawSearchResponse> citations) {

    public static LawAnswerResponse from(LawAnswer result) {
        var answer = switch (result.status()) {
            case ANSWERED -> result.answer();
            case NOT_FOUND -> "Tôi không tìm thấy quy định cho câu hỏi này trong dữ liệu hiện có.";
            case UNVERIFIED -> "Tôi chưa thể đưa ra câu trả lời đáng tin cậy cho câu hỏi này.";
        };
        // đặt ngay đầu câu trả lời để máy hiểu sai thì người hỏi thấy liền
        if (result.understood() != null) {
            answer = "Tôi hiểu câu hỏi là: " + result.understood() + "\n" + answer;
        }
        return new LawAnswerResponse(result.status(), answer,
                result.citations().stream().map(LawSearchResponse::from).toList());
    }
}
