package com.example.app.infrastructure.adapter.outbound.mysql.jpa;

import com.example.app.domain.model.Product;
import com.example.app.infrastructure.adapter.outbound.mysql.jpa.entity.ProductEntity;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
interface ProductMapper {

    ProductEntity toEntity(Product product);

    Product toDomain(ProductEntity entity);
}
