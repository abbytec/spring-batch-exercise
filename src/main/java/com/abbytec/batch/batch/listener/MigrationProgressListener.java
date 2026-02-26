package com.abbytec.batch.batch.listener;

import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.domain.models.RawProduct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.listener.ChunkListener;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.stereotype.Component;

@Component
public class MigrationProgressListener implements ChunkListener<RawProduct, Product>, StepExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(MigrationProgressListener.class);

    private long startTime = 0;
    private StepExecution stepExecution;

    // ── StepExecutionListener ──────────────────────────────────────────

    @Override
    public void beforeStep(StepExecution stepExecution) {
        this.stepExecution = stepExecution;
        startTime = System.currentTimeMillis();
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("🚀 Migración iniciada (esta instancia)");
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        long elapsed = System.currentTimeMillis() - startTime;
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("✅ Migración finalizada en {}s (esta instancia)", elapsed / 1000);
        log.info("   📖 Leídos: {} | ✅ Escritos: {} | 🔁 Filtrados: {} | ❌ Skipped: {}",
                stepExecution.getReadCount(),
                stepExecution.getWriteCount(),
                stepExecution.getFilterCount(),
                stepExecution.getSkipCount());
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        return stepExecution.getExitStatus();
    }

    // ── ChunkListener ──────────────────────────────────────────────────

    @Override
    public void afterChunk(Chunk<Product> chunk) {
        long readCount = stepExecution.getReadCount();
        long writeCount = stepExecution.getWriteCount();
        long filterCount = stepExecution.getFilterCount();
        long elapsed = System.currentTimeMillis() - startTime;
        double itemsPerSec = readCount / Math.max(elapsed / 1000.0, 0.001);

        log.info("📦 Leídos: {} | ✅ {} escritos | 🔁 {} filtrados | ⚡ {} items/s",
                readCount,
                writeCount,
                filterCount,
                String.format("%.0f", itemsPerSec));
    }

    @Override
    public void onChunkError(Exception exception, Chunk<Product> chunk) {
        log.error("❌ Error en chunk — Causa: {}", exception.getMessage());
    }
}
