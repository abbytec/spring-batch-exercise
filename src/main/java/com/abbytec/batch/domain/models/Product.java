package com.abbytec.batch.domain.models;

import com.abbytec.batch.domain.enums.PriceTier;
import com.abbytec.batch.domain.enums.ProductCategory;

import lombok.Getter;
import lombok.AllArgsConstructor;

@Getter
@AllArgsConstructor
public class Product {
    private String id;
    private String sku;
    private String name;
    private double price;
    private ProductCategory category;
    private PriceTier priceTier;
}
