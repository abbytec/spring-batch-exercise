package com.abbytec.batch.infrastructure.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.abbytec.batch.infrastructure.persistence.RawProductEntity;

public interface RawProductJpaRepository extends JpaRepository<RawProductEntity, Long> {
    Page<RawProductEntity> findAll(Pageable pageable);
}