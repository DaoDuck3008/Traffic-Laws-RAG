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
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "answer_log")
@Getter
@Setter
@NoArgsConstructor
public class AnswerLogEntity {

    @Id
    private UUID id;
    private String userId;
    private String question;
    private String status;

    @Column(columnDefinition = "text")
    private String answer;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> retrieved;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> cited;

    private Integer durationMs;
    private Boolean correct;
    private String feedbackNote;
    private Instant createdAt;
}
