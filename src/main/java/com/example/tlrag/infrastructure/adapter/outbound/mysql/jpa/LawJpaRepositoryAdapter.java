package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.domain.model.LawAmendment;
import com.example.tlrag.domain.model.LawDetail;
import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.LawEntry;
import com.example.tlrag.domain.model.Penalty;
import com.example.tlrag.domain.model.SearchableChunk;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawChunkEntity;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawDocumentEntity;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawPenaltyEntity;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawQuestionEntity;
import com.github.f4b6a3.uuid.UuidCreator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Hiện thực port bằng JPA: đổi model của domain thành ba bảng. */
@Repository
@RequiredArgsConstructor
class LawJpaRepositoryAdapter implements LawRepositoryPort {

    private final LawDocumentJpaRepository documents;
    private final LawChunkJpaRepository chunks;
    private final LawPenaltyJpaRepository penalties;
    private final LawQuestionJpaRepository questions;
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
        entries.forEach(entry -> insert(documentId, entry, subjects, document.effectiveFrom(), null));
    }

    private void insert(UUID documentId, LawEntry entry, List<String> subjects, LocalDate effectiveFrom,
            String amendedBy) {
        var chunk = entry.chunk();
        var entity = new LawChunkEntity();
        // UUIDv7 tăng theo thời gian nên id giữ đúng thứ tự trong văn bản
        entity.setId(UuidCreator.getTimeOrderedEpoch());
        entity.setDocumentId(documentId);
        // BO_SUNG vẫn lưu để đối chiếu nguồn, nhưng không đưa vào tìm kiếm
        entity.setChunkType(chunk.supplementary() ? "BO_SUNG" : "VI_PHAM");
        entity.setCitation(chunk.citation());
        entity.setArticle(chunk.article());
        entity.setClause(chunk.clause());
        entity.setPoint(chunk.point());
        entity.setContent(chunk.content());
        entity.setContext(chunk.context());
        entity.setSubjects(subjects);
        entity.setEffectiveFrom(effectiveFrom);
        entity.setAmendedBy(amendedBy);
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

    @Override
    public String findArticleHeading(String documentCode, String articleCitation) {
        return articleChunk(documentCode, Integer.parseInt(articleCitation.replace("Điều ", "")))
                .getContext().lines().findFirst().orElseThrow();
    }

    @Override
    public boolean addChunks(String documentCode, String amendedBy, LocalDate effectiveFrom, List<LawEntry> entries) {
        var sibling = articleChunk(documentCode, entries.getFirst().chunk().article());
        if (chunks.findByDocumentIdAndCitationAndEffectiveToIsNull(sibling.getDocumentId(),
                entries.getFirst().chunk().citation()).isPresent()) {
            return false;
        }
        entries.forEach(entry -> insert(sibling.getDocumentId(), entry, List.copyOf(sibling.getSubjects()),
                effectiveFrom, amendedBy));
        return true;
    }

    private LawChunkEntity articleChunk(String documentCode, int article) {
        return documents.findByCode(documentCode)
                .flatMap(document -> chunks.findFirstByDocumentIdAndArticleOrderById(document.getId(), article))
                .orElseThrow(() -> new IllegalStateException("Chưa nạp Điều " + article + " của " + documentCode));
    }

    @Override
    public List<SearchableChunk> findSearchable() {
        var asked = questions.findAll(Sort.by("id")).stream()
                .collect(Collectors.groupingBy(LawQuestionEntity::getChunkId,
                        Collectors.mapping(LawQuestionEntity::getQuestion, Collectors.toList())));
        return chunks.findByChunkTypeOrderById("VI_PHAM").stream()
                .map(c -> new SearchableChunk(c.getId(), c.getContext(), c.getContent(), c.getSubjects(),
                        c.getEffectiveFrom(), c.getEffectiveTo(), asked.getOrDefault(c.getId(), List.of())))
                .toList();
    }

    @Override
    public boolean amend(String documentCode, String amendedBy, LocalDate effectiveFrom, LawAmendment amendment) {
        var current = documents.findByCode(documentCode)
                .flatMap(document -> chunks.findByDocumentIdAndCitationAndEffectiveToIsNull(document.getId(),
                        amendment.citation()))
                .orElseThrow(() -> new IllegalStateException("Không có đoạn đang hiệu lực: " + amendment.citation()));
        if (amendedBy.equals(current.getAmendedBy())) {
            return false;
        }
        var next = new LawChunkEntity();
        next.setId(UuidCreator.getTimeOrderedEpoch());
        next.setDocumentId(current.getDocumentId());
        next.setChunkType(current.getChunkType());
        next.setCitation(current.getCitation());
        next.setArticle(current.getArticle());
        next.setClause(current.getClause());
        next.setPoint(current.getPoint());
        next.setContent(amendment.applyTo(current.getContent()));
        next.setContext(current.getContext());
        next.setSubjects(List.copyOf(current.getSubjects()));
        next.setEffectiveFrom(effectiveFrom);
        next.setAmendedBy(amendedBy);
        next.setCreatedAt(clock.instant());
        chunks.save(next);
        // vi phạm trước ngày này vẫn xử theo bản cũ nên giữ lại, không ghi đè
        current.setEffectiveTo(effectiveFrom.minusDays(1));
        chunks.save(current);

        penalties.findById(current.getId()).ifPresent(old -> {
            var penalty = new LawPenaltyEntity();
            penalty.setChunkId(next.getId());
            penalty.setFineMin(old.getFineMin());
            penalty.setFineMax(old.getFineMax());
            penalty.setPointsDeducted(old.getPointsDeducted());
            penalty.setSuspendMinMonths(old.getSuspendMinMonths());
            penalty.setSuspendMaxMonths(old.getSuspendMaxMonths());
            penalty.setExtraPenalty(old.getExtraPenalty());
            penalties.save(penalty);
        });
        return true;
    }

    @Override
    public void saveQuestions(UUID chunkId, List<String> texts) {
        questions.saveAll(texts.stream().map(text -> {
            var entity = new LawQuestionEntity();
            entity.setId(UuidCreator.getTimeOrderedEpoch());
            entity.setChunkId(chunkId);
            entity.setQuestion(text);
            entity.setCreatedAt(clock.instant());
            return entity;
        }).toList());
    }

    @Override
    public List<LawDetail> findDetails(List<UUID> ids) {
        var found = chunks.findAllById(ids).stream()
                .collect(Collectors.toMap(LawChunkEntity::getId, Function.identity()));
        var fines = penalties.findAllById(ids).stream()
                .collect(Collectors.toMap(LawPenaltyEntity::getChunkId, Function.identity()));
        // findAllById không giữ thứ tự nên duyệt theo ids; id còn trong index mà đã mất trong DB thì bỏ qua
        return ids.stream()
                .filter(found::containsKey)
                .map(id -> {
                    var chunk = found.get(id);
                    var fine = fines.get(id);
                    return new LawDetail(id, chunk.getCitation(), chunk.getContext(), chunk.getContent(),
                            chunk.getSubjects(), chunk.getAmendedBy(),
                            fine == null ? null
                                    : new Penalty(fine.getFineMin(), fine.getFineMax(), fine.getPointsDeducted(),
                                            fine.getSuspendMinMonths(), fine.getSuspendMaxMonths(),
                                            fine.getExtraPenalty()));
                })
                .toList();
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
