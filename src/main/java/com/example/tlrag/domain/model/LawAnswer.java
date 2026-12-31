package com.example.tlrag.domain.model;

import java.util.List;
import java.util.stream.Collectors;

/** understood cho người hỏi thấy máy hiểu câu của họ thế nào, để phát hiện khi máy hiểu sai. */
public record LawAnswer(Status status, String understood, List<Section> sections) {

    /** Một loại xe và một mức phạt. vehicle là null nếu đoạn luật không gắn với loại xe nào. */
    public record Section(Vehicle vehicle, String text, List<LawDetail> citations) {
    }

    public enum Status {
        /** Có câu trả lời và đã qua kiểm tra. */
        ANSWERED,
        /** Các đoạn tìm được không trả lời được câu hỏi. */
        NOT_FOUND,
        /** Model có trả lời nhưng không khớp nguồn nên không đưa cho người hỏi. */
        UNVERIFIED
    }

    public List<LawDetail> citations() {
        return sections.stream().flatMap(section -> section.citations().stream()).distinct().toList();
    }

    /**
     * Câu trả lời dạng chữ. Tên xe và căn cứ do code ghi theo nguồn: model từng đọc
     * "khoản 1a" thành "điểm a khoản 1".
     */
    public String text() {
        return sections.stream()
                .map(section -> (section.vehicle() == null ? "" : section.vehicle().label() + ": ") + section.text()
                        + ". Căn cứ: " + section.citations().stream().map(LawDetail::citation)
                                .collect(Collectors.joining("; "))
                        + ".")
                .collect(Collectors.joining("\n"));
    }
}
