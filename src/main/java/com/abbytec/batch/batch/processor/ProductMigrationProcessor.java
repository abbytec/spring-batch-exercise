package com.abbytec.batch.batch.processor;

import com.abbytec.batch.application.ports.out.ProcessedProductCache;
import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.domain.models.RawProduct;
import com.abbytec.batch.domain.service.ProductEnrichmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProductMigrationProcessor implements ItemProcessor<RawProduct, Product> {

    private final ProductEnrichmentService enrichmentService;
    private final ProcessedProductCache cache;

    /**
     * Transforma un RawProduct en un Product limpio.
     *
     * Devuelve null (= descartado por Spring Batch) si:
     * - El SKU ya fue procesado en una ejecución anterior (Redis: processed:sku:*)
     * - Otro nodo ya está procesando este SKU (Redis: processing:sku:*)
     */
    @Override
    public Product process(RawProduct raw) {
        if (cache.isAlreadyProcessed(raw.sku())) {
            return null;
        }

        if (!cache.tryLock(raw.sku())) {
            return null; // otro nodo lo está procesando
        }

        try {
            return enrichmentService.enrichProduct(raw);
        } catch (Exception e) {
            cache.releaseLock(raw.sku()); // limpia el lock si falla el enriquecimiento
            throw e;
        }
    }
}
