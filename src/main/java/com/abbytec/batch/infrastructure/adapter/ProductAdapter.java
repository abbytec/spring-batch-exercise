package com.abbytec.batch.infrastructure.adapter;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.abbytec.batch.application.ports.out.ProductWriter;
import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.infrastructure.mapper.ProductMapper;
import com.abbytec.batch.infrastructure.repository.ProductJpaRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ProductAdapter implements ProductWriter {

    private static final Logger log = LoggerFactory.getLogger(ProductAdapter.class);

    private final ProductJpaRepository jpaRepository;

    @Override
    public void save(Product product) {
        jpaRepository.save(ProductMapper.toEntity(product));
    }

    /**
     * Inserta solo los productos cuyo SKU no exista ya en la tabla products.
     * Esto hace al writer idempotente: si el job se interrumpió a mitad de un chunk
     * y al reiniciar reprocesa los mismos items, no falla por duplicate key.
     */
    @Override
    public void saveAll(List<Product> products) {
        List<String> skus = products.stream().map(Product::sku).toList();

        Set<String> existingSkus = jpaRepository.findAllBySkuIn(skus).stream()
                .map(e -> e.getSku())
                .collect(Collectors.toSet());

        List<Product> newProducts = products.stream()
                .filter(p -> !existingSkus.contains(p.sku()))
                .toList();

        if (!existingSkus.isEmpty()) {
            log.debug("🔁 Writer idempotente: {} SKUs ya existían en BD — descartados", existingSkus.size());
        }

        if (!newProducts.isEmpty()) {
            jpaRepository.saveAll(newProducts.stream()
                    .map(ProductMapper::toEntity)
                    .toList());
        }
    }
}
