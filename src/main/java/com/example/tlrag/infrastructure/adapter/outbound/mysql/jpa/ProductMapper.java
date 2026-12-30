package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.domain.model.Product;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.ProductEntity;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
interface ProductMapper {

    ProductEntity toEntity(Product product);

    Product toDomain(ProductEntity entity);
}
