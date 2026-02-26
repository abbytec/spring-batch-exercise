package com.abbytec.batch.domain.service;

import com.abbytec.batch.domain.enums.PriceTier;
import com.abbytec.batch.domain.enums.ProductCategory;
import com.abbytec.batch.domain.models.Product;
import com.abbytec.batch.domain.models.RawProduct;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProductEnrichmentServiceTest {

    private ProductEnrichmentService service;

    @BeforeEach
    void setUp() {
        service = new ProductEnrichmentService();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Construye un RawProduct con valores neutros, sobreescribiendo solo el campo
     * relevante.
     */
    private RawProduct raw(String name, String price, String category) {
        return new RawProduct("1", "SKU-TEST", name, price, category);
    }

    // =========================================================================
    // cleanName
    // =========================================================================

    @Nested
    @DisplayName("cleanName — limpieza del nombre")
    class CleanNameTests {

        @Test
        @DisplayName("Elimina espacios al inicio y al final")
        void trimLeadingAndTrailingSpaces() {
            Product result = service.enrichProduct(raw("  Laptop Gamer PRO  ", "10.0", "ACCESORIOS"));
            assertThat(result.name()).isEqualTo("Laptop Gamer PRO");
        }

        @Test
        @DisplayName("Nombre sin espacios extra queda igual")
        void nameWithoutExtraSpacesUnchanged() {
            Product result = service.enrichProduct(raw("Monitor 27 pulgadas 4K", "10.0", "ACCESORIOS"));
            assertThat(result.name()).isEqualTo("Monitor 27 pulgadas 4K");
        }

        @Test
        @DisplayName("Solo espacios al inicio")
        void trimOnlyLeadingSpaces() {
            Product result = service.enrichProduct(raw("  parlante portátil JBL", "10.0", "ACCESORIOS"));
            assertThat(result.name()).isEqualTo("parlante portátil JBL");
        }

        @Test
        @DisplayName("Solo espacios al final")
        void trimOnlyTrailingSpaces() {
            Product result = service.enrichProduct(raw("Soporte Monitor Doble  ", "10.0", "ACCESORIOS"));
            assertThat(result.name()).isEqualTo("Soporte Monitor Doble");
        }
    }

    // =========================================================================
    // parsePrice
    // =========================================================================

    @Nested
    @DisplayName("parsePrice — parseo del precio")
    class ParsePriceTests {

        @Test
        @DisplayName("Precio numérico limpio")
        void plainNumericPrice() {
            Product result = service.enrichProduct(raw("X", "1299.99", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(1299.99);
        }

        @Test
        @DisplayName("Precio con espacios alrededor")
        void priceWithSurroundingSpaces() {
            Product result = service.enrichProduct(raw("X", "  120  ", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(120.0);
        }

        @Test
        @DisplayName("Precio con prefijo 'USD '")
        void priceWithUsdPrefix() {
            Product result = service.enrichProduct(raw("X", "USD 450.00", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(450.00);
        }

        @Test
        @DisplayName("Precio con sufijo ' USD'")
        void priceWithUsdSuffix() {
            Product result = service.enrichProduct(raw("X", "109.99 USD", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(109.99);
        }

        @Test
        @DisplayName("Precio con prefijo '$'")
        void priceWithDollarPrefix() {
            Product result = service.enrichProduct(raw("X", "$ 18.75", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(18.75);
        }

        @Test
        @DisplayName("Precio con sufijo '$'")
        void priceWithDollarSuffix() {
            Product result = service.enrichProduct(raw("X", "35.00$", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(35.00);
        }

        @Test
        @DisplayName("Precio solo entero sin decimales")
        void integerOnlyPrice() {
            Product result = service.enrichProduct(raw("X", "450", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(450.0);
        }

        @Test
        @DisplayName("Precio inválido 'GRATIS' retorna 0.0")
        void invalidPriceGratisReturnsZero() {
            Product result = service.enrichProduct(raw("X", "GRATIS", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("Precio inválido 'N/A' retorna 0.0")
        void invalidPriceNaReturnsZero() {
            Product result = service.enrichProduct(raw("X", "N/A", "ACCESORIOS"));
            assertThat(result.price()).isEqualTo(0.0);
        }
    }

    // =========================================================================
    // normalizeCategory
    // =========================================================================

    @Nested
    @DisplayName("normalizeCategory — normalización de categoría")
    class NormalizeCategoryTests {

        @Test
        @DisplayName("Categoría ya en mayúsculas exactas")
        void exactUpperCaseCategory() {
            Product result = service.enrichProduct(raw("X", "10.0", "ELECTRONICA"));
            assertThat(result.category()).isEqualTo(ProductCategory.ELECTRONICA);
        }

        @Test
        @DisplayName("Categoría en minúsculas")
        void lowerCaseCategory() {
            Product result = service.enrichProduct(raw("X", "10.0", "electronica"));
            assertThat(result.category()).isEqualTo(ProductCategory.ELECTRONICA);
        }

        @Test
        @DisplayName("Categoría AUDIO en minúsculas")
        void audioCategoryLowerCase() {
            Product result = service.enrichProduct(raw("X", "10.0", "audio"));
            assertThat(result.category()).isEqualTo(ProductCategory.AUDIO);
        }

        @Test
        @DisplayName("Categoría REDES")
        void redesCategory() {
            Product result = service.enrichProduct(raw("X", "10.0", "REDES"));
            assertThat(result.category()).isEqualTo(ProductCategory.REDES);
        }

        @Test
        @DisplayName("Categoría completamente desconocida cae en ACCESORIOS por defecto")
        void unknownCategoryDefaultsToAccesorios() {
            Product result = service.enrichProduct(raw("X", "10.0", "DESCONOCIDA"));
            assertThat(result.category()).isEqualTo(ProductCategory.ACCESORIOS);
        }
    }

    // =========================================================================
    // calculatePriceTier
    // =========================================================================

    @Nested
    @DisplayName("calculatePriceTier — cálculo del tier de precio")
    class CalculatePriceTierTests {

        @Test
        @DisplayName("Precio 0.0 es BAJO")
        void zeroPriceIsBajo() {
            Product result = service.enrichProduct(raw("X", "0", "ACCESORIOS"));
            assertThat(result.priceTier()).isEqualTo(PriceTier.BAJO);
        }

        @Test
        @DisplayName("Precio menor a 1000 es BAJO")
        void priceBelowThousandIsBajo() {
            Product result = service.enrichProduct(raw("X", "999.99", "ACCESORIOS"));
            assertThat(result.priceTier()).isEqualTo(PriceTier.BAJO);
        }

        @Test
        @DisplayName("Precio exactamente 1000 es MEDIO (límite inferior)")
        void priceAt1000IsMedio() {
            Product result = service.enrichProduct(raw("X", "1000.00", "ACCESORIOS"));
            assertThat(result.priceTier()).isEqualTo(PriceTier.MEDIO);
        }

        @Test
        @DisplayName("Precio entre 1000 y 5000 es MEDIO")
        void priceBetween1000And5000IsMedio() {
            Product result = service.enrichProduct(raw("X", "2500.00", "ACCESORIOS"));
            assertThat(result.priceTier()).isEqualTo(PriceTier.MEDIO);
        }

        @Test
        @DisplayName("Precio exactamente 4999.99 es MEDIO (límite superior)")
        void priceAt4999IsMedio() {
            Product result = service.enrichProduct(raw("X", "4999.99", "ACCESORIOS"));
            assertThat(result.priceTier()).isEqualTo(PriceTier.MEDIO);
        }

        @Test
        @DisplayName("Precio exactamente 5000 es ALTO (límite inferior)")
        void priceAt5000IsAlto() {
            Product result = service.enrichProduct(raw("X", "5000.00", "ACCESORIOS"));
            assertThat(result.priceTier()).isEqualTo(PriceTier.ALTO);
        }

        @Test
        @DisplayName("Precio mayor a 5000 es ALTO")
        void priceAbove5000IsAlto() {
            Product result = service.enrichProduct(raw("X", "9999.99", "ACCESORIOS"));
            assertThat(result.priceTier()).isEqualTo(PriceTier.ALTO);
        }
    }

    // =========================================================================
    // enrichProduct — integración de todos los pasos
    // =========================================================================

    @Nested
    @DisplayName("enrichProduct — integración de transformaciones")
    class EnrichProductTests {

        @Test
        @DisplayName("Producto del seed SKU-001: Laptop Gamer (caso feliz)")
        void sku001LaptopGamerHappyPath() {
            RawProduct raw = new RawProduct("1", "SKU-001", "  Laptop Gamer PRO  ", "1299.99", "ELECTRONICA");
            Product result = service.enrichProduct(raw);

            assertThat(result.sku()).isEqualTo("SKU-001");
            assertThat(result.name()).isEqualTo("Laptop Gamer PRO");
            assertThat(result.price()).isEqualTo(1299.99);
            assertThat(result.category()).isEqualTo(ProductCategory.ELECTRONICA);
            assertThat(result.priceTier()).isEqualTo(PriceTier.MEDIO);
        }

        @Test
        @DisplayName("Producto del seed SKU-022: precio 'GRATIS' queda en 0.0 y tier BAJO")
        void sku022GratisPrice() {
            RawProduct raw = new RawProduct("22", "SKU-022", "  funda tablet universal ", "GRATIS", "accesorios");
            Product result = service.enrichProduct(raw);

            assertThat(result.name()).isEqualTo("funda tablet universal");
            assertThat(result.price()).isEqualTo(0.0);
            assertThat(result.category()).isEqualTo(ProductCategory.ACCESORIOS);
            assertThat(result.priceTier()).isEqualTo(PriceTier.BAJO);
        }

        @Test
        @DisplayName("Producto del seed SKU-004: precio con prefijo 'USD '")
        void sku004UsdPrefixPrice() {
            RawProduct raw = new RawProduct("4", "SKU-004", "Monitor 27 pulgadas 4K", "USD 450.00", "electrónica ");
            Product result = service.enrichProduct(raw);

            assertThat(result.price()).isEqualTo(450.00);
            assertThat(result.priceTier()).isEqualTo(PriceTier.BAJO);
        }

        @Test
        @DisplayName("El id y sku se preservan sin modificación")
        void idAndSkuArePreserved() {
            RawProduct raw = new RawProduct("99", "SKU-099", "X", "10.0", "AUDIO");
            Product result = service.enrichProduct(raw);

            assertThat(result.id()).isEqualTo("99");
            assertThat(result.sku()).isEqualTo("SKU-099");
        }
    }
}
