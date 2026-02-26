package com.abbytec.batch.batch.writer;

import com.abbytec.batch.application.ports.out.ProcessedProductCache;
import com.abbytec.batch.application.ports.out.ProductWriter;
import com.abbytec.batch.domain.models.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ProductItemWriter implements ItemWriter<Product> {

    private final ProductWriter productWriter;
    private final ProcessedProductCache cache;

    /**
     * Recibe el chunk completo de productos ya procesados.
     * 1. Persiste todos en BD de una vez (saveAll).
     * 2. Marca cada SKU como procesado en Redis con TTL 24h.
     *
     * Si saveAll falla → Spring Batch hace rollback → los SKUs no se marcan en
     * Redis.
     */
    @Override
    public void write(Chunk<? extends Product> chunk) {
        List<Product> products = List.copyOf(chunk.getItems());

        productWriter.saveAll(products);

        // Un solo pipeline Redis para todo el chunk (en vez de N round-trips
        // individuales)
        cache.markAllAsProcessed(products.stream().map(Product::sku).toList());
    }
}
