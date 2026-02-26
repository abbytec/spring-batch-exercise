package com.abbytec.batch.domain.models;

import com.abbytec.batch.domain.enums.PriceTier;
import com.abbytec.batch.domain.enums.ProductCategory;

public record Product(String id, String sku, String name, double price, ProductCategory category, PriceTier priceTier) {
}
