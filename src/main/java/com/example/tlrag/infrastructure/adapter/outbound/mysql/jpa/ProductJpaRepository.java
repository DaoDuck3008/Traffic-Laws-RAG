package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {
}
