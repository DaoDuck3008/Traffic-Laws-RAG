# Nạp Điều 7 vào ba bảng

```
file .txt → LawTextParser → PenaltyExtractor → LawImportService → MySQL
```

Làm theo thứ tự. Sau mỗi bước biên dịch bằng `.\mvnw.cmd -q test-compile`.

## Bước 1. Sửa collation (V3)

`V2` đã chạy nên không sửa nó. Collation mặc định không phân biệt dấu, coi "Điểm d" và "Điểm đ" là trùng nhau.

`src/main/resources/db/migration/V3__law_chunk_accent_sensitive.sql`

```sql
-- collation mặc định không phân biệt dấu nên coi "Điểm d" và "Điểm đ" là một
ALTER TABLE law_chunk
    MODIFY citation VARCHAR(100) COLLATE utf8mb4_0900_as_cs NOT NULL,
    MODIFY point VARCHAR(5) COLLATE utf8mb4_0900_as_cs;
```

## Bước 2. Domain: cắt đoạn

Java thuần. `LawChunk` là một điểm, `LawTextParser` cắt file `.txt` thành các `LawChunk`.

`src/main/java/com/example/tlrag/domain/model/LawChunk.java`

```java
package com.example.tlrag.domain.model;

public record LawChunk(int article, String articleTitle, int clause, String clauseText,
        String point, String pointText) {

    public String citation() {
        String clausePart = "khoản " + clause + " Điều " + article;
        return point == null ? "Khoản " + clause + " Điều " + article : "Điểm " + point + " " + clausePart;
    }

    public String content() {
        return point == null ? clauseText : pointText;
    }

    public String context() {
        String header = "Điều " + article + ". " + articleTitle;
        return point == null ? header : header + "\nKhoản " + clause + ". " + clauseText;
    }

    /** Khoản 12, 13 chỉ ghi hình phạt đi kèm, không mô tả hành vi. */
    public boolean supplementary() {
        return clauseText.startsWith("Ngoài việc");
    }
}
```

`src/main/java/com/example/tlrag/domain/model/LawTextParser.java`

```java
package com.example.tlrag.domain.model;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LawTextParser {

    private static final Pattern ARTICLE = Pattern.compile("Điều (\\d+)\\.\\s*(.+)");
    private static final Pattern CLAUSE = Pattern.compile("(\\d+)\\.\\s+(.+)");
    private static final Pattern POINT = Pattern.compile("([a-zđ])\\)\\s+(.+)");

    public List<LawChunk> parse(String text) {
        var chunks = new ArrayList<LawChunk>();
        int article = 0, clause = 0;
        String title = "", clauseText = "";
        boolean hasPoint = false;
        // bỏ cả ký tự BOM mà Notepad hay thêm vào đầu file
        var clean = Normalizer.normalize(text, Normalizer.Form.NFC)
                .replace("\uFEFF", "").replace('\u00A0', ' ');

        for (String line : clean.lines().map(String::strip).filter(l -> !l.isEmpty()).toList()) {
            Matcher a = ARTICLE.matcher(line), c = CLAUSE.matcher(line), p = POINT.matcher(line);
            if (p.matches() && clause > 0) {
                chunks.add(new LawChunk(article, title, clause, clauseText, p.group(1), p.group(2)));
                hasPoint = true;
                continue;
            }
            if (!a.matches() && !c.matches()) {
                throw new IllegalStateException("Dòng không nhận dạng được: " + line);
            }
            if (clause > 0 && !hasPoint) {
                chunks.add(new LawChunk(article, title, clause, clauseText, null, null));
            }
            hasPoint = false;
            if (a.matches()) {
                article = Integer.parseInt(a.group(1));
                title = a.group(2);
                clause = 0;
            } else {
                clause = Integer.parseInt(c.group(1));
                clauseText = c.group(2);
            }
        }
        if (clause > 0 && !hasPoint) {
            chunks.add(new LawChunk(article, title, clause, clauseText, null, null));
        }
        return chunks;
    }
}
```

## Bước 3. Domain: tách mức phạt

Phần đáng đọc kỹ nhất. `base` đọc tiền phạt từ câu dẫn của khoản. `apply` đọc khoản 12, 13 và gắn tước bằng, trừ điểm vào đúng đoạn.

`src/main/java/com/example/tlrag/domain/model/Penalty.java`

```java
package com.example.tlrag.domain.model;

public record Penalty(Long fineMin, Long fineMax, Integer pointsDeducted,
        Integer suspendMinMonths, Integer suspendMaxMonths, String extraPenalty) {
}
```

`src/main/java/com/example/tlrag/domain/model/LawEntry.java`

```java
package com.example.tlrag.domain.model;

/** penalty là null với đoạn không phải hành vi vi phạm. */
public record LawEntry(LawChunk chunk, Penalty penalty) {
}
```

`src/main/java/com/example/tlrag/domain/model/LawDocument.java`

```java
package com.example.tlrag.domain.model;

import java.time.LocalDate;

public record LawDocument(String code, String title, LocalDate issuedDate,
        LocalDate effectiveFrom, String sourceUrl) {
}
```

`src/main/java/com/example/tlrag/domain/model/PenaltyExtractor.java`

```java
package com.example.tlrag.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class PenaltyExtractor {

    private static final Pattern FINE =
            Pattern.compile("Phạt tiền từ ([\\d.]+) đồng đến ([\\d.]+) đồng");
    private static final Pattern REFERENCES = Pattern.compile("quy định tại (.+?) Điều này");
    private static final Pattern GROUP =
            Pattern.compile("((?:điểm [a-zđ],?\\s*)*)khoản (\\d+)");
    private static final Pattern POINT_REF = Pattern.compile("điểm ([a-zđ])(?!\\p{L})");
    private static final Pattern POINTS = Pattern.compile("bị trừ điểm giấy phép lái xe (\\d+) điểm");
    private static final Pattern SUSPEND = Pattern.compile("từ (\\d+) tháng đến (\\d+) tháng");
    private static final Pattern CONFISCATE = Pattern.compile("còn bị (tịch thu [^;.]+)");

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

    private Penalty base(LawChunk chunk) {
        var fine = FINE.matcher(chunk.clauseText());
        boolean fined = fine.find();
        String extra = chunk.clauseText().startsWith("Tịch thu phương tiện") ? "Tịch thu phương tiện" : null;
        return new Penalty(fined ? money(fine.group(1)) : null, fined ? money(fine.group(2)) : null,
                null, null, null, extra);
    }

    /** Đọc "điểm a, điểm b khoản 3; khoản 5" rồi gắn hình phạt vào đúng các đoạn đó. */
    private void apply(LawChunk source, List<LawEntry> entries) {
        String text = source.content();
        var references = REFERENCES.matcher(text);
        if (!references.find()) {
            throw new IllegalStateException("Không đọc được tham chiếu: " + source.citation());
        }
        // mỗi nhóm là "các điểm (nếu có) + một khoản", các nhóm cách nhau bằng ";" hoặc ","
        var groups = GROUP.matcher(references.group(1));
        while (groups.find()) {
            int clause = Integer.parseInt(groups.group(2));
            var points = POINT_REF.matcher(groups.group(1)).results().map(m -> m.group(1)).toList();
            if (points.isEmpty()) {
                // chỉ ghi "khoản 5": áp dụng cho mọi điểm của khoản đó
                update(entries, clause, null, text);
            } else {
                points.forEach(point -> update(entries, clause, point, text));
            }
        }
    }

    private void update(List<LawEntry> entries, int clause, String point, String text) {
        boolean found = false;
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            var chunk = entry.chunk();
            if (entry.penalty() != null && chunk.clause() == clause
                    && (point == null || point.equals(chunk.point()))) {
                entries.set(i, new LawEntry(chunk, merge(entry.penalty(), text)));
                found = true;
            }
        }
        if (!found) {
            throw new IllegalStateException("Không có đoạn: khoản " + clause + " điểm " + point);
        }
    }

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

    private static long money(String value) {
        return Long.parseLong(value.replace(".", ""));
    }
}
```

## Bước 4. Application: port và service

Service chỉ điều phối: cắt, tách phạt, lưu. Nạp lại thì bỏ qua.

`src/main/java/com/example/tlrag/application/port/inbound/LawImportUseCase.java`

```java
package com.example.tlrag.application.port.inbound;

import com.example.tlrag.domain.model.LawDocument;

import java.util.List;

public interface LawImportUseCase {

    /** Trả về số đoạn đã lưu, 0 nếu điều này đã được nạp. */
    int importArticle(LawDocument document, String text, List<String> subjects);
}
```

`src/main/java/com/example/tlrag/application/port/outbound/LawRepositoryPort.java`

```java
package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.LawEntry;

import java.util.List;

public interface LawRepositoryPort {

    boolean existsArticle(String documentCode, int article);

    void save(LawDocument document, List<LawEntry> entries, List<String> subjects);
}
```

`src/main/java/com/example/tlrag/application/service/LawImportService.java`

```java
package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.LawImportUseCase;
import com.example.tlrag.application.port.outbound.LawRepositoryPort;
import com.example.tlrag.domain.model.LawDocument;
import com.example.tlrag.domain.model.LawTextParser;
import com.example.tlrag.domain.model.PenaltyExtractor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LawImportService implements LawImportUseCase {

    private final LawRepositoryPort repository;

    @Override
    @Transactional
    public int importArticle(LawDocument document, String text, List<String> subjects) {
        var chunks = new LawTextParser().parse(text);
        if (chunks.isEmpty() || repository.existsArticle(document.code(), chunks.getFirst().article())) {
            return 0;
        }
        var entries = new PenaltyExtractor().extract(chunks);
        repository.save(document, entries, subjects);
        return entries.size();
    }
}
```

## Bước 5. Adapter MySQL

Entity, repository và adapter, cùng kiểu với `Product`.

`src/main/java/com/example/tlrag/infrastructure/adapter/outbound/mysql/jpa/entity/LawDocumentEntity.java`

```java
package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "law_document")
@Getter
@Setter
@NoArgsConstructor
public class LawDocumentEntity {

    @Id
    private UUID id;
    private String code;
    private String title;
    private LocalDate issuedDate;
    private LocalDate effectiveFrom;
    private String sourceUrl;
    private Instant createdAt;
}
```

`src/main/java/com/example/tlrag/infrastructure/adapter/outbound/mysql/jpa/entity/LawChunkEntity.java`

```java
package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "law_chunk")
@Getter
@Setter
@NoArgsConstructor
public class LawChunkEntity {

    @Id
    private UUID id;
    private UUID documentId;
    private String chunkType;
    private String citation;
    private Integer article;
    private Integer clause;
    private String point;

    @Column(columnDefinition = "text")
    private String content;

    @Column(columnDefinition = "text")
    private String context;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> subjects;

    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private Instant createdAt;
}
```

`src/main/java/com/example/tlrag/infrastructure/adapter/outbound/mysql/jpa/entity/LawPenaltyEntity.java`

```java
package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "law_penalty")
@Getter
@Setter
@NoArgsConstructor
public class LawPenaltyEntity {

    @Id
    private UUID chunkId;
    private Long fineMin;
    private Long fineMax;
    private Integer pointsDeducted;
    private Integer suspendMinMonths;
    private Integer suspendMaxMonths;
    private String extraPenalty;
}
```

`src/main/java/com/example/tlrag/infrastructure/adapter/outbound/mysql/jpa/LawDocumentJpaRepository.java`

```java
package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawDocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface LawDocumentJpaRepository extends JpaRepository<LawDocumentEntity, UUID> {

    Optional<LawDocumentEntity> findByCode(String code);
}
```

`src/main/java/com/example/tlrag/infrastructure/adapter/outbound/mysql/jpa/LawChunkJpaRepository.java`

```java
package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawChunkEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface LawChunkJpaRepository extends JpaRepository<LawChunkEntity, UUID> {

    boolean existsByDocumentIdAndArticle(UUID documentId, Integer article);
}
```

`src/main/java/com/example/tlrag/infrastructure/adapter/outbound/mysql/jpa/LawPenaltyJpaRepository.java`

```java
package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawPenaltyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface LawPenaltyJpaRepository extends JpaRepository<LawPenaltyEntity, UUID> {
}
```

`src/main/java/com/example/tlrag/infrastructure/adapter/outbound/mysql/jpa/LawJpaRepositoryAdapter.java`

```java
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
    public void save(LawDocument document, List<LawEntry> entries, List<String> subjects) {
        var documentId = documents.findByCode(document.code())
                .orElseGet(() -> documents.save(toEntity(document)))
                .getId();
        for (var entry : entries) {
            var chunk = entry.chunk();
            var entity = new LawChunkEntity();
            entity.setId(UuidCreator.getTimeOrderedEpoch());
            entity.setDocumentId(documentId);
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
```

## Bước 6. Chạy nạp dữ liệu

Runner chỉ chạy khi bật cờ `app.law-import.enabled`.

`src/main/java/com/example/tlrag/infrastructure/adapter/inbound/cli/LawImportRunner.java`

```java
package com.example.tlrag.infrastructure.adapter.inbound.cli;

import com.example.tlrag.application.port.inbound.LawImportUseCase;
import com.example.tlrag.domain.model.LawDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.law-import.enabled", havingValue = "true")
class LawImportRunner implements ApplicationRunner {

    private final LawImportUseCase lawImport;

    @Override
    public void run(ApplicationArguments args) throws IOException {
        var decree = new LawDocument("168/2024/NĐ-CP",
                "Quy định xử phạt vi phạm hành chính về trật tự, an toàn giao thông trong lĩnh vực "
                        + "giao thông đường bộ; trừ điểm, phục hồi điểm giấy phép lái xe",
                LocalDate.of(2024, 12, 26), LocalDate.of(2025, 1, 1),
                "https://congbao.chinhphu.vn/van-ban/nghi-dinh-so-168-2024-nd-cp-43733.htm");
        var text = new ClassPathResource("data/nd168-dieu7.txt").getContentAsString(StandardCharsets.UTF_8);
        int saved = lawImport.importArticle(decree, text, List.of("XE_MAY"));
        log.info("Law import: saved {} chunks", saved);
    }
}
```

## Chạy và kiểm tra

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--app.law-import.enabled=true"
```

Log phải có `Law import: saved 72 chunks`. Dừng app bằng `Ctrl+C`. Trong DBeaver:

```sql
SELECT c.citation, p.fine_min, p.fine_max, p.points_deducted, p.suspend_min_months, p.suspend_max_months
FROM law_chunk c JOIN law_penalty p ON p.chunk_id = c.id
WHERE (c.clause = 7 AND c.point = 'c') OR (c.clause = 9 AND c.point = 'd');
```

| Đoạn | Tiền phạt | Trừ điểm | Tước bằng |
|---|---|---|---|
| Điểm c khoản 7 (đèn đỏ) | 4–6 triệu | 4 | không |
| Điểm d khoản 9 (cồn) | 8–10 triệu | không | 22–24 tháng |

Tổng: 72 dòng `law_chunk` (65 `VI_PHAM`, 7 `BO_SUNG`), 65 dòng `law_penalty`.

Sửa file `.txt` rồi muốn nạp lại thì xóa dữ liệu cũ trước:

```sql
DELETE FROM law_penalty;
DELETE FROM law_chunk;
DELETE FROM law_document;
```
