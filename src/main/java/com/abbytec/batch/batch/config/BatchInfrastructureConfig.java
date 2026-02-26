package com.abbytec.batch.batch.config;

import javax.sql.DataSource;

import org.springframework.batch.core.configuration.support.JdbcDefaultBatchConfiguration;
import org.springframework.context.annotation.Configuration;

import lombok.RequiredArgsConstructor;

/**
 * Configura Spring Batch para usar un JobRepository JDBC (PostgreSQL)
 * en lugar del ResourcelessJobRepository (in-memory) que viene por defecto
 * en Spring Boot 4 / Spring Batch 6.
 *
 * Las tablas de metadatos se crean automáticamente via spring.sql.init
 * usando el schema-postgresql.sql embebido en spring-batch-core.jar.
 *
 * Esto habilita:
 * - Persistencia de metadatos de ejecución del job
 * - Restart desde el último chunk commiteado
 * - Tracking de estado (COMPLETED, FAILED, etc.)
 */
@Configuration
@RequiredArgsConstructor
public class BatchInfrastructureConfig extends JdbcDefaultBatchConfiguration {

    private final DataSource dataSource;

    @Override
    protected DataSource getDataSource() {
        return dataSource;
    }
}
