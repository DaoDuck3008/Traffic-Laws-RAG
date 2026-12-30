package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.LawEntry;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawChunkEntity;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawDocumentEntity;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawPenaltyEntity;
import com.github.f4b6a3.uuid.UuidCreator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.util.List;

/** Hiện thực port bằng JPA: đổi model của domain thành ba bảng. */
@Repository
@RequiredArgsConstructor
class LawJpaRepositoryAdapter implements LawRepositoryPort {

    private final LawDocumentJpaRepository documents;
    private final LawChunkJpaRepository chunks;
    private final LawPenaltyJpaRepository penalties;
    private final Clock clock;

    @Override
    public boolean existsArticle(String documentCode, int article) {
        return documents.findByCode(documentCode)
                .map(document -> chunks.existsByDocumentIdAndArticle(document.getId(), article))
                .orElse(false);
    }

    @Override
    // được gọi bên trong giao dịch của service
    public void save(LawDocument document, List<LawEntry> entries, List<String> subjects) {
        // văn bản chỉ tạo một lần, nạp Điều 6 sau sẽ dùng lại dòng này
        var documentId = documents.findByCode(document.code())
                .orElseGet(() -> documents.save(toEntity(document)))
                .getId();
        for (var entry : entries) {
            var chunk = entry.chunk();
            var entity = new LawChunkEntity();
            // UUIDv7 tăng theo thời gian nên id giữ đúng thứ tự trong văn bản
            entity.setId(UuidCreator.getTimeOrderedEpoch());
            entity.setDocumentId(documentId);
            // BO_SUNG vẫn lưu để đối chiếu nguồn, nhưng sau này không đưa vào tìm kiếm
            entity.setChunkType(chunk.supplementary() ? "BO_SUNG" : "VI_PHAM");
            entity.setCitation(chunk.citation());
            entity.setArticle(chunk.article());
            entity.setClause(chunk.clause());
            entity.setPoint(chunk.point());
            entity.setContent(chunk.content());
            entity.setContext(chunk.context());
            entity.setSubjects(subjects);
            entity.setEffectiveFrom(document.effectiveFrom());
            entity.setCreatedAt(clock.instant());
            chunks.save(entity);

            // chỉ đoạn vi phạm mới có dòng law_penalty, chung id với đoạn
            var penalty = entry.penalty();
            if (penalty != null) {
                var row = new LawPenaltyEntity();
                row.setChunkId(entity.getId());
                row.setFineMin(penalty.fineMin());
                row.setFineMax(penalty.fineMax());
                row.setPointsDeducted(penalty.pointsDeducted());
                row.setSuspendMinMonths(penalty.suspendMinMonths());
                row.setSuspendMaxMonths(penalty.suspendMaxMonths());
                row.setExtraPenalty(penalty.extraPenalty());
                penalties.save(row);
            }
        }
    }

    private LawDocumentEntity toEntity(LawDocument document) {
        var entity = new LawDocumentEntity();
        entity.setId(UuidCreator.getTimeOrderedEpoch());
        entity.setCode(document.code());
        entity.setTitle(document.title());
        entity.setIssuedDate(document.issuedDate());
        entity.setEffectiveFrom(document.effectiveFrom());
        entity.setSourceUrl(document.sourceUrl());
        entity.setCreatedAt(clock.instant());
        return entity;
    }
}
