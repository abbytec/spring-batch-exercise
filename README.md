# Batch — Sistema de Migración y Enriquecimiento de Productos

## Stack

| Componente      | Tecnología                  |
| --------------- | --------------------------- |
| Framework       | Spring Boot 4.0.3 / Java 17 |
| Procesamiento   | Spring Batch                |
| Base de datos   | PostgreSQL 17               |
| Caché           | Redis 7                     |
| Persistencia    | Spring Data JPA             |
| Infraestructura | Docker Compose              |

---

## Consigna

Una empresa necesita migrar su catálogo de productos desde una tabla legacy (`raw_products`) hacia una tabla nueva (`products`) con datos normalizados y enriquecidos. El proceso debe ejecutarse **por lotes**.

### Requisitos funcionales

1. **Leer** productos crudos desde la tabla `raw_products` (tienen campos sucios: precios como texto, nombres con espacios extra, categorías inconsistentes).
2. **Procesar** cada producto:
    - Limpiar el nombre (trim, colapsar espacios múltiples).
    - Parsear el precio a un valor numérico válido (eliminar símbolos de moneda, manejar comas decimales, descartar valores no numéricos como `"GRATIS"` o `"N/A"`).
    - Normalizar la categoría a un conjunto finito de valores conocidos (`ELECTRONICA`, `AUDIO`, `ACCESORIOS`, `ALMACENAMIENTO`, `MOBILIARIO`, `REDES`, `IMPRESION`).
    - Calcular un campo `price_tier` (`bajo` / `medio` / `alto`) según reglas de negocio.
3. **Verificar en Redis** si el producto (por su código SKU) ya fue procesado en una ejecución anterior. Si ya existe en caché, omitirlo.
4. **Escribir** los productos procesados en la tabla `products` y registrar su SKU en Redis con un **TTL de 24 horas**.
5. El job debe ser **restartable**: si falla a mitad de ejecución, debe poder retomarse desde donde quedó.

### Requisitos técnicos

- **Arquitectura hexagonal** (puertos y adaptadores). La lógica de negocio **no** debe conocer Spring Batch, JPA ni Redis.
- **Tests unitarios** para la lógica de dominio.
- **Tests de integración** para el job completo.

---

## Estructura de datos

### `raw_products` (origen — datos sucios)

| Columna    | Tipo           | Notas                           |
| ---------- | -------------- | ------------------------------- |
| `id`       | `SERIAL PK`    |                                 |
| `sku`      | `VARCHAR(20)`  | Único                           |
| `name`     | `VARCHAR(255)` | Espacios extra, casing variado  |
| `price`    | `VARCHAR(50)`  | Texto con símbolos, comas, etc. |
| `category` | `VARCHAR(100)` | Typos, casing inconsistente     |

### `products` (destino — datos limpios)

| Columna        | Tipo            | Notas                     |
| -------------- | --------------- | ------------------------- |
| `id`           | `SERIAL PK`     |                           |
| `sku`          | `VARCHAR(20)`   | Único                     |
| `name`         | `VARCHAR(255)`  | Limpio                    |
| `price`        | `NUMERIC(10,2)` | Numérico válido           |
| `category`     | `VARCHAR(100)`  | Normalizada               |
| `price_tier`   | `VARCHAR(10)`   | `bajo` / `medio` / `alto` |
| `processed_at` | `TIMESTAMP`     | Default `NOW()`           |

---

## Cómo correr la infraestructura

```bash
# Levantar PostgreSQL y Redis
docker compose up -d

# Seed de datos sucios (requiere psycopg2-binary)
pip install psycopg2-binary
python init/seed.py
```

---

## Cómo compilar y ejecutar

```bash
./gradlew bootRun
```
