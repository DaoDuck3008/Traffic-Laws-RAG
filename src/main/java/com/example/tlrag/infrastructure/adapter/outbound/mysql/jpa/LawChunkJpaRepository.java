package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawChunkEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface LawChunkJpaRepository extends JpaRepository<LawChunkEntity, UUID> {

    boolean existsByDocumentIdAndArticle(UUID documentId, Integer article);
}
