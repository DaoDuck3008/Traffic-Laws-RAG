package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "law_question")
@Getter
@Setter
@NoArgsConstructor
public class LawQuestionEntity {

    @Id
    private UUID id;
    private UUID chunkId;
    private String question;
    private Instant createdAt;
}
