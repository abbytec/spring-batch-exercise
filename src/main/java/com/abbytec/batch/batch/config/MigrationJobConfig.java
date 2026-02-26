package com.abbytec.batch.batch.config;

import com.abbytec.batch.batch.listener.FaultTolerantJobListener;
import com.abbytec.batch.batch.listener.MigrationProgressListener;
import com.abbytec.batch.batch.processor.ProductMigrationProcessor;
import com.abbytec.batch.batch.reader.RawProductItemReader;
import com.abbytec.batch.batch.writer.ProductItemWriter;
import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.domain.models.RawProduct;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.listener.ChunkListener;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.support.SynchronizedItemStreamReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@RequiredArgsConstructor
public class MigrationJobConfig {

    private static final int CHUNK_SIZE = 500;
    private static final int THREAD_COUNT = Runtime.getRuntime().availableProcessors(); // ajusta según núcleos
                                                                                        // disponibles

    private final JobRepository jobRepository;

    @Bean
    public Job migrationJob(Step migrationStep, FaultTolerantJobListener faultTolerantListener) {
        return new JobBuilder("migrationJob", jobRepository)
                .listener(faultTolerantListener)
                .start(migrationStep)
                .build();
    }

    @Bean
    public Step migrationStep(RawProductItemReader reader,
            ProductMigrationProcessor processor,
            ProductItemWriter writer,
            MigrationProgressListener progressListener,
            AsyncTaskExecutor batchTaskExecutor) {

        // SynchronizedItemStreamReader hace thread-safe el acceso al buffer/página
        // del reader cuando varios hilos del TaskExecutor leen concurrentemente.
        SynchronizedItemStreamReader<RawProduct> syncReader = new SynchronizedItemStreamReader<>(reader);

        return new StepBuilder("migrationStep", jobRepository)
                .<RawProduct, Product>chunk(CHUNK_SIZE)
                .reader(syncReader)
                .processor(processor)
                .writer(writer)
                .listener((StepExecutionListener) progressListener)
                .listener((ChunkListener<RawProduct, Product>) progressListener)
                .taskExecutor(batchTaskExecutor)
                .build();
    }

    /**
     * Pool de hilos dedicado para el Step.
     * CallerRunsPolicy: cuando el pool está lleno, el hilo llamador
     * ejecuta el chunk directamente en lugar de lanzar RejectedExecutionException.
     */
    @Bean
    public AsyncTaskExecutor batchTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(THREAD_COUNT);
        executor.setMaxPoolSize(THREAD_COUNT);
        executor.setQueueCapacity(Integer.MAX_VALUE);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setThreadNamePrefix("batch-worker-");
        executor.initialize();
        return executor;
    }
}
