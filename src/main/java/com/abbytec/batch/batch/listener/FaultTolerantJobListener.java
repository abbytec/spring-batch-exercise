package com.abbytec.batch.batch.listener;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Listener tolerante a fallos con <b>graceful shutdown</b>.
 *
 * <h3>Estrategia de dos capas:</h3>
 * <ol>
 * <li><b>SmartLifecycle (graceful)</b> — Ante Ctrl+C / SIGTERM, Spring llama
 * {@code stop()} ANTES de destruir Redis/JPA. Señalamos
 * {@code jobExecution.stop()} y esperamos a que el step termine
 * el chunk actual de forma limpia. Estado resultante: STOPPED.</li>
 * <li><b>JVM shutdown hook (fallback)</b> — Si la JVM muere abruptamente
 * (SIGKILL, OOM) sin pasar por SmartLifecycle, el hook marca la
 * ejecución como FAILED vía JDBC directo.</li>
 * </ol>
 *
 * <h3>Limpieza de ejecuciones stale:</h3>
 * En {@code beforeJob}, busca ejecuciones huérfanas (STARTED/STOPPING)
 * de crashes anteriores y las marca como FAILED para permitir el restart.
 */
@Component
@RequiredArgsConstructor
public class FaultTolerantJobListener implements JobExecutionListener, SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(FaultTolerantJobListener.class);
    private static final long GRACEFUL_TIMEOUT_MS = 30_000;

    private final JobRepository jobRepository;

    private volatile JobExecution currentExecution;
    private volatile boolean running;
    private Thread shutdownHook;

    // ── JobExecutionListener ───────────────────────────────────────────

    @Override
    public void beforeJob(JobExecution jobExecution) {
        cleanupStaleExecutions(jobExecution);
        this.currentExecution = jobExecution;
        this.running = true;
        registerShutdownHook(jobExecution);
        log.info("🛡️ Protección fault-tolerant activada para ejecución {}", jobExecution.getId());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        this.running = false;
        this.currentExecution = null;
        removeShutdownHook();
        log.info("🛡️ Job terminó con estado: {} — protección desactivada", jobExecution.getStatus());
    }

    // ── SmartLifecycle (graceful shutdown) ──────────────────────────────
    // Se ejecuta ANTES de que Spring destruya Redis, JPA, Hikari.
    // Fase MAX_VALUE = este bean se detiene PRIMERO en el shutdown.

    @Override
    public void start() {
        // no-op: el ciclo de vida real lo maneja beforeJob/afterJob
    }

    @Override
    public void stop() {
        stop(() -> {
        });
    }

    @Override
    public void stop(Runnable callback) {
        try {
            if (currentExecution != null && currentExecution.isRunning()) {
                log.warn("⏳ Graceful shutdown — señalando stop al job (ejecución {})", currentExecution.getId());
                // Señalar a Spring Batch que deje de procesar chunks nuevos
                currentExecution.setStatus(BatchStatus.STOPPING);
                currentExecution.getStepExecutions().forEach(step -> {
                    if (step.getStatus() == BatchStatus.STARTED) {
                        step.setTerminateOnly();
                    }
                });

                // Esperar a que el step actual termine su chunk y el job cierre limpio
                long deadline = System.currentTimeMillis() + GRACEFUL_TIMEOUT_MS;
                while (running && System.currentTimeMillis() < deadline) {
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }

                if (running) {
                    log.warn("⚠️ Timeout esperando al job — forzando estado FAILED");
                    forceMarkFailed(currentExecution);
                } else {
                    log.info("✅ Job detenido limpiamente");
                }
            }
        } finally {
            this.running = false;
            callback.run();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE; // se detiene primero, se inicia último
    }

    // ── JVM shutdown hook (fallback para SIGKILL/OOM) ──────────────────

    private void registerShutdownHook(JobExecution jobExecution) {
        shutdownHook = new Thread(() -> {
            // Solo actúa si SmartLifecycle no pudo manejar el shutdown
            if (!running) {
                return;
            }
            log.warn("⚠️ JVM shutdown abrupto — marcando ejecución {} como FAILED (fallback)", jobExecution.getId());
            forceMarkFailed(jobExecution);
            log.warn("✅ Ejecución {} marcada como FAILED — restart disponible en próximo arranque",
                    jobExecution.getId());
        }, "batch-shutdown-hook");

        Runtime.getRuntime().addShutdownHook(shutdownHook);
    }

    private void removeShutdownHook() {
        if (shutdownHook != null) {
            try {
                Runtime.getRuntime().removeShutdownHook(shutdownHook);
            } catch (IllegalStateException e) {
                // JVM ya está en proceso de shutdown, ignorar
            }
            shutdownHook = null;
        }
    }

    // ── Forzar estado FAILED ───────────────────────────────────────────

    private void forceMarkFailed(JobExecution jobExecution) {
        try {
            jobExecution.setStatus(BatchStatus.FAILED);
            jobExecution.setExitStatus(ExitStatus.FAILED
                    .addExitDescription("Shutdown — marcado por FaultTolerantJobListener"));
            jobExecution.setEndTime(LocalDateTime.now());

            jobExecution.getStepExecutions().forEach(step -> {
                if (step.getStatus() == BatchStatus.STARTED || step.getStatus() == BatchStatus.STOPPING) {
                    step.setStatus(BatchStatus.FAILED);
                    step.setExitStatus(ExitStatus.FAILED.addExitDescription("Shutdown forzado"));
                    step.setEndTime(LocalDateTime.now());
                    try {
                        jobRepository.update(step);
                    } catch (Exception e) {
                        log.error("No se pudo actualizar step {}: {}", step.getStepName(), e.getMessage());
                    }
                }
            });

            jobRepository.update(jobExecution);
        } catch (Exception e) {
            log.error("No se pudo marcar la ejecución como FAILED: {}", e.getMessage());
        }
    }

    // ── Limpieza de ejecuciones stale ──────────────────────────────────

    private void cleanupStaleExecutions(JobExecution currentExecution) {
        var jobName = currentExecution.getJobInstance().getJobName();
        var staleExecutions = jobRepository.findRunningJobExecutions(jobName)
                .stream()
                .filter(exec -> exec.getId() != currentExecution.getId())
                .toList();

        if (staleExecutions.isEmpty()) {
            return;
        }

        log.warn("🔧 Encontradas {} ejecuciones stale de '{}' — limpiando…", staleExecutions.size(), jobName);

        for (var stale : staleExecutions) {
            stale.setStatus(BatchStatus.FAILED);
            stale.setExitStatus(ExitStatus.FAILED.addExitDescription(
                    "Ejecución huérfana — limpiada por FaultTolerantJobListener"));
            stale.setEndTime(LocalDateTime.now());

            stale.getStepExecutions().forEach(step -> {
                if (step.getStatus() == BatchStatus.STARTED || step.getStatus() == BatchStatus.STARTING
                        || step.getStatus() == BatchStatus.STOPPING) {
                    step.setStatus(BatchStatus.FAILED);
                    step.setExitStatus(ExitStatus.FAILED.addExitDescription("Ejecución huérfana"));
                    step.setEndTime(LocalDateTime.now());
                    jobRepository.update(step);
                }
            });

            jobRepository.update(stale);
            log.warn("   ✅ Ejecución {} marcada como FAILED", stale.getId());
        }
    }
}
