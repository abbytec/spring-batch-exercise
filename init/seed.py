"""
Seed script para inicializar la tabla raw_products con datos sucios de ejemplo.

Uso:
  pip install psycopg2-binary
  python seed.py

Requiere que el contenedor de PostgreSQL esté corriendo (docker compose up -d postgres).
"""

import psycopg2
import random

DB_CONFIG = {
    "host": "localhost",
    "port": 5432,
    "dbname": "batch_db",
    "user": "batch_user",
    "password": "batch_pass",
}

RAW_PRODUCTS = [
    # (sku, name (sucio), price (texto sucio), category (inconsistente))
    ("SKU-001", "  Laptop Gamer PRO  ",       "1299.99",     "ELECTRONICA"),
    ("SKU-002", "mouse inalámbrico",          " 25.50 ",     "electronica"),
    ("SKU-003", "  TECLADO   mecánico RGB ",  "89,90",       "Electrónica"),
    ("SKU-004", "Monitor 27 pulgadas 4K",     "USD 450.00",  "electrónica "),
    ("SKU-005", "Auriculares  Bluetooth  ",   "35.00$",      " AUDIO"),
    ("SKU-006", "  parlante portátil JBL",    "  120  ",     "audio"),
    ("SKU-007", "Cable HDMI 2m",              "8.5",         "Accesorios"),
    ("SKU-008", " webcam   1080p ",           "42,99",       "ACCESORIOS"),
    ("SKU-009", "Hub USB  3.0  7 puertos",    "$ 18.75",     "accesorios "),
    ("SKU-010", "SSD 1TB NVMe",               "109.99 USD",  "ALMACENAMIENTO"),
    ("SKU-011", "  disco duro externo 2TB ",  "  79.00",     "Almacenamieto"),  # typo intencional
    ("SKU-012", "Pendrive 64GB   USB-C",      "12.30",       "almacenamiento"),
    ("SKU-013", "Silla Ergonómica  Oficina",  "299,00",      "MOBILIARIO"),
    ("SKU-014", " escritorio standing desk  ", "450",         "mobiliario"),
    ("SKU-015", "Soporte Monitor Doble",      "65.00 $",     " Mobiliario"),
    ("SKU-016", "Mousepad XXL  90x40 ",       "15,50",       "ACCESORIOS"),
    ("SKU-017", " Cargador USB-C 65W  ",      "28.00",       "electronica"),
    ("SKU-018", "Micrófono Condensador  USB", "  75.99  ",   "Audio "),
    ("SKU-019", "Router WiFi 6  ",            "89.00$",      "REDES"),
    ("SKU-020", "  switch gigabit 8 puertos", "$ 32.50",     "redes"),
    ("SKU-021", "Tablet 10 pulgadas",         "199.99",      " Electronica"),
    ("SKU-022", "  funda tablet universal ",  "GRATIS",      "accesorios"),  # precio no numérico
    ("SKU-023", "Batería Externa  20000mAh",  "39,99",       " electronica"),
    ("SKU-024", "Adaptador   DisplayPort",    "N/A",         "ACCESORIOS"),  # precio inválido
    ("SKU-025", " Impresora Láser Color  ",   "329.00",      "IMPRESION"),
    ("SKU-026", "Toner Compatible  Negro",    "22.50  ",     "impresion "),
    ("SKU-027", "Papel A4  Resma 500 hojas",  "6,80",        " Impresión"),
    ("SKU-028", "  Lámpara LED Escritorio",   "45.00",       "MOBILIARIO"),
    ("SKU-029", "Reposamuñecas  Gel  ",       " 14.99 ",     "accesorios"),
    ("SKU-030", "Memoria RAM DDR5  16GB",     "  85  ",      "Almacenamiento"),
]


def main():
    conn = psycopg2.connect(**DB_CONFIG)
    conn.autocommit = True
    cur = conn.cursor()

    # Crear tabla raw_products
    cur.execute("""
        DROP TABLE IF EXISTS raw_products CASCADE;
        CREATE TABLE raw_products (
            id          SERIAL PRIMARY KEY,
            sku         VARCHAR(20)  NOT NULL UNIQUE,
            name        VARCHAR(255) NOT NULL,
            price       VARCHAR(50)  NOT NULL,
            category    VARCHAR(100) NOT NULL
        );
    """)

    # Crear tabla products (destino)
    cur.execute("""
        DROP TABLE IF EXISTS products CASCADE;
        CREATE TABLE products (
            id              SERIAL PRIMARY KEY,
            sku             VARCHAR(20)  NOT NULL UNIQUE,
            name            VARCHAR(255) NOT NULL,
            price           NUMERIC(10,2) NOT NULL,
            category        VARCHAR(100) NOT NULL,
            price_tier      VARCHAR(10)  NOT NULL,
            processed_at    TIMESTAMP    NOT NULL DEFAULT NOW()
        );
    """)

    # Insertar datos sucios
    for sku, name, price, category in RAW_PRODUCTS:
        cur.execute(
            "INSERT INTO raw_products (sku, name, price, category) VALUES (%s, %s, %s, %s)",
            (sku, name, price, category),
        )

    cur.execute("SELECT COUNT(*) FROM raw_products;")
    count = cur.fetchone()[0]

    cur.close()
    conn.close()

    print(f"✔ Tablas creadas y {count} registros insertados en raw_products.")


if __name__ == "__main__":
    main()
