package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawDocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface LawDocumentJpaRepository extends JpaRepository<LawDocumentEntity, UUID> {

    Optional<LawDocumentEntity> findByCode(String code);
}
