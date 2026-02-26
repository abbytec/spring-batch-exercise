package com.abbytec.batch.infrastructure.mapper;

import com.abbytec.batch.domain.models.RawProduct;
import com.abbytec.batch.infrastructure.persistence.RawProductEntity;

public class RawProductMapper {
    public static RawProduct toDomain(RawProductEntity entity) {
        return new RawProduct(
                entity.getId(),
                entity.getSku(),
                entity.getName(),
                entity.getPrice(),
                entity.getCategory());
    }
}
