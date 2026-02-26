package com.abbytec.batch.batch.config;

import com.abbytec.batch.batch.processor.ProductMigrationProcessor;
import com.abbytec.batch.batch.reader.RawProductItemReader;
import com.abbytec.batch.batch.writer.ProductItemWriter;
import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.domain.models.RawProduct;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class MigrationJobConfig {

    private static final int CHUNK_SIZE = 10;

    private final JobRepository jobRepository;

    @Bean
    public Job migrationJob(Step migrationStep) {
        return new JobBuilder("migrationJob", jobRepository)
                .start(migrationStep)
                .build();
    }

    @Bean
    public Step migrationStep(RawProductItemReader reader,
            ProductMigrationProcessor processor,
            ProductItemWriter writer) {
        return new StepBuilder("migrationStep", jobRepository)
                .<RawProduct, Product>chunk(CHUNK_SIZE)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }
}
