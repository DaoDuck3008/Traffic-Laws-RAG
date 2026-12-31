package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawQuestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface LawQuestionJpaRepository extends JpaRepository<LawQuestionEntity, UUID> {
}
