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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class MigrationJobConfig {

    private static final int CHUNK_SIZE = 500;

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
            MigrationProgressListener progressListener) {
        return new StepBuilder("migrationStep", jobRepository)
                .<RawProduct, Product>chunk(CHUNK_SIZE)
                .reader(reader)
                .stream(reader)
                .processor(processor)
                .writer(writer)
                .listener((StepExecutionListener) progressListener)
                .listener((ChunkListener<RawProduct, Product>) progressListener)
                .build();
    }
}
