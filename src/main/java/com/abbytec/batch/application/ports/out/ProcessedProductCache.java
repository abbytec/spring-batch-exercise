package com.abbytec.batch.application.ports.out;

public interface ProcessedProductCache {

    /** Verifica si el SKU ya fue migrado exitosamente en una ejecución anterior. */
    boolean isAlreadyProcessed(String sku);

    /**
     * Intenta adquirir un lock temporal sobre el SKU.
     * Devuelve true si este nodo "ganó" el procesamiento.
     * Devuelve false si otro nodo ya lo está procesando.
     */
    boolean tryLock(String sku);

    /** Libera el lock temporal (en caso de error durante el procesamiento). */
    void releaseLock(String sku);

    /** Marca el SKU como procesado definitivamente con TTL de 24h. */
    void markAsProcessed(String sku);

    /**
     * Versión bulk de markAsProcessed: persiste todos los SKUs del chunk
     * en un único pipeline Redis (un solo round-trip de red).
     */
    void markAllAsProcessed(java.util.List<String> skus);
}