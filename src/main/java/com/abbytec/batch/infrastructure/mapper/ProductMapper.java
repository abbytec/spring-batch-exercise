package com.abbytec.batch.infrastructure.mapper;

import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.infrastructure.persistence.ProductEntity;

public class ProductMapper {

    public static ProductEntity toEntity(Product product) {
        return ProductEntity.builder()
                .id(product.id())
                .sku(product.sku())
                .name(product.name())
                .price(product.price())
                .category(product.category().name())
                .priceTier(product.priceTier().name())
                .processedAt(java.time.LocalDateTime.now())
                .build();
    }
}
