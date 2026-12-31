package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawChunkEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface LawChunkJpaRepository extends JpaRepository<LawChunkEntity, UUID> {

    boolean existsByDocumentIdAndArticle(UUID documentId, Integer article);

    Optional<LawChunkEntity> findFirstByDocumentIdAndArticleOrderById(UUID documentId, Integer article);

    Optional<LawChunkEntity> findByDocumentIdAndCitationAndEffectiveToIsNull(UUID documentId, String citation);

    List<LawChunkEntity> findByChunkTypeOrderById(String chunkType);
}
