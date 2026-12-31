package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.LawQuestionUseCase;
import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.application.port.outbound.QuestionGeneratorPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Từ lóng thì vô hạn nhưng đoạn luật thì hữu hạn, nên nhờ model viết sẵn các cách hỏi cho
 * từng đoạn. Làm một lần lúc nạp, không tốn thêm khi có người hỏi.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LawQuestionService implements LawQuestionUseCase {

    private static final int MAX_QUESTIONS = 10;
    private static final int MAX_LENGTH = 300;

    private final LawRepositoryPort repository;
    private final QuestionGeneratorPort generator;

    @Override
    public int generateMissing() {
        // không dùng một giao dịch chung: lỗi giữa chừng thì phần đã trả tiền vẫn còn,
        // chạy lại chỉ làm tiếp các đoạn còn thiếu
        var missing = repository.findSearchable().stream().filter(chunk -> chunk.questions().isEmpty()).toList();
        int done = 0;
        for (var chunk : missing) {
            var questions = generator.generate(chunk.text()).stream()
                    .map(String::strip)
                    .filter(question -> !question.isEmpty() && question.length() <= MAX_LENGTH)
                    .distinct()
                    .limit(MAX_QUESTIONS)
                    .toList();
            repository.saveQuestions(chunk.id(), questions);
            log.info("Law questions: {}/{} chunks, {} questions", ++done, missing.size(), questions.size());
        }
        return done;
    }
}
