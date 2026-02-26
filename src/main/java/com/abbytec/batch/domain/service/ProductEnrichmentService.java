package com.abbytec.batch.domain.service;

import org.springframework.stereotype.Service;

import com.abbytec.batch.domain.enums.PriceTier;
import com.abbytec.batch.domain.enums.ProductCategory;
import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.domain.models.RawProduct;

@Service
public class ProductEnrichmentService {
    private String cleanName(String name) {
        return name.trim();
    }

    private double parsePrice(String price) {
        try {
            return Double.parseDouble(price.replaceAll("[^0-9.]", ""));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private ProductCategory normalizeCategory(String category) {
        try {
            return ProductCategory.valueOf(category.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ProductCategory.ACCESORIOS; // Default category
        }
    }

    private PriceTier calculatePriceTier(double price) {
        if (price < 1000) {
            return PriceTier.BAJO;
        } else if (price < 5000) {
            return PriceTier.MEDIO;
        } else {
            return PriceTier.ALTO;
        }
    }

    public Product enrichProduct(RawProduct rawProduct) {
        String cleanedName = cleanName(rawProduct.name());
        double parsedPrice = parsePrice(rawProduct.price());
        ProductCategory normalizedCategory = normalizeCategory(rawProduct.category());
        PriceTier priceTier = calculatePriceTier(parsedPrice);

        return new Product(
                null, // ID se asignará al guardar en BD
                rawProduct.sku(),
                cleanedName,
                parsedPrice,
                normalizedCategory,
                priceTier);
    }

}
