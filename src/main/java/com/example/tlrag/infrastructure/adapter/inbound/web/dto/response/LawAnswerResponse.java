package com.example.tlrag.infrastructure.adapter.inbound.web.dto.response;

import com.example.tlrag.domain.model.LawAnswer;
import com.example.tlrag.domain.model.Vehicle;

import java.util.List;
import java.util.UUID;

/**
 * sections để giao diện tự trình bày, answer là cùng nội dung ở dạng chữ. Mỗi phần kèm
 * nguyên văn điều luật để người hỏi tự đối chiếu.
 */
public record LawAnswerResponse(UUID id, LawAnswer.Status status, String understood, String answer,
        List<Section> sections) {

    public record Section(Vehicle vehicle, String text, List<LawSearchResponse> citations) {
    }

    public static LawAnswerResponse from(UUID id, LawAnswer result) {
        var answer = switch (result.status()) {
            case ANSWERED -> result.text();
            case NOT_FOUND -> "Tôi không tìm thấy quy định cho câu hỏi này trong dữ liệu hiện có.";
            case UNVERIFIED -> "Tôi chưa thể đưa ra câu trả lời đáng tin cậy cho câu hỏi này.";
        };
        return new LawAnswerResponse(id, result.status(), result.understood(), answer,
                result.sections().stream()
                        .map(section -> new Section(section.vehicle(), section.text(),
                                section.citations().stream().map(LawSearchResponse::from).toList()))
                        .toList());
    }
}
