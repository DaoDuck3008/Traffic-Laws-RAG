package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.LawPenaltyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface LawPenaltyJpaRepository extends JpaRepository<LawPenaltyEntity, UUID> {
}
