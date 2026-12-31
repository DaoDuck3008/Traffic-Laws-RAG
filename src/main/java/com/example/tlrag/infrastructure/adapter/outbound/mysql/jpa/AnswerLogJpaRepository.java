package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.AnswerLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

interface AnswerLogJpaRepository extends JpaRepository<AnswerLogEntity, UUID> {

    long countByCreatedAtGreaterThanEqual(Instant from);

    long countByUserIdAndCreatedAtGreaterThanEqual(String userId, Instant from);

    Optional<AnswerLogEntity> findByIdAndUserId(UUID id, String userId);
}
