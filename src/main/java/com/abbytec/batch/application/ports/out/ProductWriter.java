package com.abbytec.batch.application.ports.out;

import java.util.List;

import com.abbytec.batch.domain.models.Product;

public interface ProductWriter {
    void save(Product product);

    void saveAll(List<Product> products);
}
