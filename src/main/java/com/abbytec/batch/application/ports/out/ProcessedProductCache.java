package com.abbytec.batch.application.ports.out;

public interface ProcessedProductCache {
    boolean isAlreadyProcessed(String sku);

    void markAsProcessed(String sku);
}