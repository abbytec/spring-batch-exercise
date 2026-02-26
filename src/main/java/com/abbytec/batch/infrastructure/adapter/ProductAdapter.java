package com.abbytec.batch.infrastructure.adapter;

import org.springframework.stereotype.Component;

import com.abbytec.batch.application.ports.out.ProductWriter;
import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.infrastructure.mapper.ProductMapper;
import com.abbytec.batch.infrastructure.repository.ProductJpaRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ProductAdapter implements ProductWriter {

    private final ProductJpaRepository jpaRepository;

    @Override
    public void save(Product product) {
        jpaRepository.save(ProductMapper.toEntity(product));
    }

}
