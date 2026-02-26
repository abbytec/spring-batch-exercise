package com.abbytec.batch.infrastructure.adapter;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import com.abbytec.batch.domain.models.RawProduct;
import com.abbytec.batch.infrastructure.repository.RawProductJpaRepository;

import lombok.RequiredArgsConstructor;

import com.abbytec.batch.application.ports.out.RawProductReader;
import com.abbytec.batch.infrastructure.mapper.RawProductMapper;

@Component
@RequiredArgsConstructor
public class RawProductAdapter implements RawProductReader {

    private final RawProductJpaRepository jpaRepository;

    @Override
    public List<RawProduct> findPage(int page, int size) {
        return jpaRepository.findAll(PageRequest.of(page, size))
                .stream()
                .map(RawProductMapper::toDomain)
                .toList();
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }
}
