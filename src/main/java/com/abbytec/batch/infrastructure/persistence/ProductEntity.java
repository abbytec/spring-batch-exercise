package com.abbytec.batch.infrastructure.persistence;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Entity
@Table(name = "products")
@Getter
@AllArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Builder()
public class ProductEntity {
    @Id
    private String id;
    private String sku;
    private String name;
    private Double price;
    private String category;
    private String priceTier;
    private LocalDateTime processedAt;
}
