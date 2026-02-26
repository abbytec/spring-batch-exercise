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

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Component
public class MigrationProgressListener implements ChunkListener<RawProduct, Product>, StepExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(MigrationProgressListener.class);
    private static final long INTERVAL_MS = 1_000;

    private long startTime = 0;
    private volatile StepExecution stepExecution;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "progress-logger");
        t.setDaemon(true);
        return t;
    });
    private ScheduledFuture<?> logTask;

    // ── StepExecutionListener ──────────────────────────────────────────

    @Override
    public void beforeStep(StepExecution stepExecution) {
        this.stepExecution = stepExecution;
        startTime = System.currentTimeMillis();
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("🚀 Migración iniciada (esta instancia)");
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

        // Timer de fondo: logea el progreso cada segundo independientemente
        // de cuántos threads estén procesando chunks en paralelo.
        logTask = scheduler.scheduleAtFixedRate(this::logProgress, INTERVAL_MS, INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        if (logTask != null) {
            logTask.cancel(false);
        }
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
        // El progreso lo maneja el timer; aquí solo capturamos errores de chunk.
    }

    @Override
    public void onChunkError(Exception exception, Chunk<Product> chunk) {
        log.error("❌ Error en chunk — Causa: {}", exception.getMessage());
    }

    // ── Progreso ───────────────────────────────────────────────────────

    private void logProgress() {
        try {
            StepExecution se = stepExecution;
            if (se == null)
                return;

            long readCount = se.getReadCount();
            long writeCount = se.getWriteCount();
            long filterCount = se.getFilterCount();
            long elapsed = System.currentTimeMillis() - startTime;
            double itemsPerSec = readCount / Math.max(elapsed / 1000.0, 0.001);

            log.info("📦 Leídos: {} | ✅ {} escritos | 🔁 {} filtrados | ⚡ {} items/s",
                    readCount,
                    writeCount,
                    filterCount,
                    String.format("%.0f", itemsPerSec));
        } catch (Exception e) {
            log.warn("⚠️ Error en progress logger: {}", e.getMessage());
        }
    }
}
