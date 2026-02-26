package com.abbytec.batch.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "raw_products")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class RawProductEntity {
    @Id
    private String id;
    private String sku;
    private String name;
    private String price;
    private String category;
}
