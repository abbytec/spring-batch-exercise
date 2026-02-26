package com.abbytec.batch.application.ports.out;

import com.abbytec.batch.domain.models.Product;

public interface ProductWriter {
    void save(Product product);
}
