package com.abbytec.batch.infrastructure.mapper;

import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.infrastructure.persistence.ProductEntity;

public class ProductMapper {

    public static ProductEntity toEntity(Product product) {
        return ProductEntity.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .price(product.getPrice())
                .category(product.getCategory().name())
                .priceTier(product.getPriceTier().name())
                .processedAt(java.time.LocalDateTime.now())
                .build();
    }
}
