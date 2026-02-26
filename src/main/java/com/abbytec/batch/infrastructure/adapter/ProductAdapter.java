package com.abbytec.batch.infrastructure.adapter;

import java.util.List;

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

    @Override
    public void saveAll(List<Product> products) {
        jpaRepository.saveAll(products.stream()
                .map(ProductMapper::toEntity)
                .toList());
    }
}
