package com.abbytec.batch.infrastructure.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.abbytec.batch.infrastructure.persistence.ProductEntity;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, String> {
}
