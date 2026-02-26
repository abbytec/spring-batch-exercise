"""
Seed script para inicializar la tabla raw_products con un volumen agresivo de datos sucios.

Uso:
  pip install psycopg2-binary redis
  python seed.py

Requiere que los contenedores de PostgreSQL y Redis estén corriendo (docker compose up -d).
"""

import psycopg2
import random
import string
import time
import redis as redis_lib

DB_CONFIG = {
    "host": "localhost",
    "port": 5432,
    "dbname": "batch_db",
    "user": "batch_user",
    "password": "batch_pass",
}

REDIS_CONFIG = {
    "host": "localhost",
    "port": 6379,
}

TOTAL_PRODUCTS = 200_000

# ── Generadores de datos sucios ──────────────────────────────────────

NAMES_BASE = [
    "Laptop Gamer PRO", "mouse inalámbrico", "TECLADO mecánico RGB",
    "Monitor 27 pulgadas 4K", "Auriculares Bluetooth", "parlante portátil JBL",
    "Cable HDMI 2m", "webcam 1080p", "Hub USB 3.0 7 puertos", "SSD 1TB NVMe",
    "disco duro externo 2TB", "Pendrive 64GB USB-C", "Silla Ergonómica Oficina",
    "escritorio standing desk", "Soporte Monitor Doble", "Mousepad XXL 90x40",
    "Cargador USB-C 65W", "Micrófono Condensador USB", "Router WiFi 6",
    "switch gigabit 8 puertos", "Tablet 10 pulgadas", "funda tablet universal",
    "Batería Externa 20000mAh", "Adaptador DisplayPort", "Impresora Láser Color",
    "Toner Compatible Negro", "Papel A4 Resma 500 hojas", "Lámpara LED Escritorio",
    "Reposamuñecas Gel", "Memoria RAM DDR5 16GB", "Tarjeta Gráfica RTX",
    "Fuente de Poder 750W", "Gabinete Gaming RGB", "Ventilador 120mm",
    "Pasta Térmica Premium", "Extensor WiFi Mesh", "Cámara IP 360",
    "Disco M.2 NVMe 2TB", "Base Notebook Refrigerante", "Joystick Bluetooth",
]

CATEGORIES_DIRTY = [
    "ELECTRONICA", "electronica", "Electrónica", "electrónica ", " Electronica",
    " AUDIO", "audio", "Audio ",
    "Accesorios", "ACCESORIOS", "accesorios ",
    "ALMACENAMIENTO", "Almacenamieto", "almacenamiento", "Almacenamiento",
    "MOBILIARIO", "mobiliario", " Mobiliario",
    "REDES", "redes",
    "IMPRESION", "impresion ", " Impresión",
]

PRICE_FORMATS = [
    lambda p: f"{p:.2f}",                # "89.99"
    lambda p: f" {p:.2f} ",              # " 89.99 "
    lambda p: f"USD {p:.2f}",            # "USD 89.99"
    lambda p: f"{p:.2f} USD",            # "89.99 USD"
    lambda p: f"${p:.2f}",              # "$89.99"
    lambda p: f"{p:.2f}$",              # "89.99$"
    lambda p: f"$ {p:.2f}",             # "$ 89.99"
    lambda p: f"{p:.2f} $",             # "89.99 $"
    lambda p: f"  {p}  ",               # "  89.99  "
    lambda p: f"{int(p)}",              # "89"
    lambda p: f"{p:.2f}".replace(".", ","),  # "89,99"
]

INVALID_PRICES = ["GRATIS", "N/A", "consultar", "--", "TBD", "s/p", ""]


def dirty_name(name: str) -> str:
    """Agrega ruido al nombre: espacios extra, doble espacio, casing aleatorio."""
    spaces_before = " " * random.randint(0, 4)
    spaces_after = " " * random.randint(0, 4)
    words = name.split()
    # Insertar espacios múltiples entre algunas palabras
    result = []
    for w in words:
        result.append(w)
        result.append(" " * random.randint(1, 4))
    return spaces_before + "".join(result).rstrip() + spaces_after


def dirty_price() -> str:
    """Genera un precio sucio: 95% numéricos con formato variable, 5% inválidos."""
    if random.random() < 0.05:
        return random.choice(INVALID_PRICES)
    price = round(random.uniform(1.0, 15000.0), 2)
    formatter = random.choice(PRICE_FORMATS)
    return formatter(price)


def generate_sku(index: int) -> str:
    return f"SKU-{index:07d}"


def main():
    # ── Limpiar Redis ──────────────────────────────────────────────────
    print("⏳ Limpiando claves de Redis (processed:sku:* y processing:sku:*)...")
    r = redis_lib.Redis(**REDIS_CONFIG, decode_responses=True)
    deleted = 0
    for pattern in ("processed:sku:*", "processing:sku:*"):
        cursor = 0
        while True:
            cursor, keys = r.scan(cursor, match=pattern, count=500)
            if keys:
                deleted += r.delete(*keys)
            if cursor == 0:
                break
    print(f"✔ {deleted} claves eliminadas de Redis")

    # ── Limpiar PostgreSQL ─────────────────────────────────────────────
    conn = psycopg2.connect(**DB_CONFIG)
    conn.autocommit = True
    cur = conn.cursor()

    print("⏳ Limpiando tablas anteriores...")

    # Limpiar tablas de Spring Batch metadata para poder reiniciar el job
    cur.execute("""
        DO $$ BEGIN
            IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'batch_step_execution_context') THEN
                TRUNCATE batch_step_execution_context CASCADE;
            END IF;
            IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'batch_step_execution') THEN
                TRUNCATE batch_step_execution CASCADE;
            END IF;
            IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'batch_job_execution_params') THEN
                TRUNCATE batch_job_execution_params CASCADE;
            END IF;
            IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'batch_job_execution_context') THEN
                TRUNCATE batch_job_execution_context CASCADE;
            END IF;
            IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'batch_job_execution') THEN
                TRUNCATE batch_job_execution CASCADE;
            END IF;
            IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'batch_job_instance') THEN
                TRUNCATE batch_job_instance CASCADE;
            END IF;
        END $$;
    """)

    # Recrear tablas de datos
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

    # Inserción masiva con batch de 5000
    BATCH_SIZE = 5000
    print(f"⏳ Insertando {TOTAL_PRODUCTS:,} registros en raw_products...")
    start = time.time()

    batch = []
    for i in range(1, TOTAL_PRODUCTS + 1):
        sku = generate_sku(i)
        name = dirty_name(random.choice(NAMES_BASE))
        price = dirty_price()
        category = random.choice(CATEGORIES_DIRTY)
        batch.append((sku, name, price, category))

        if len(batch) >= BATCH_SIZE:
            args = ",".join(
                cur.mogrify("(%s, %s, %s, %s)", row).decode() for row in batch
            )
            cur.execute(f"INSERT INTO raw_products (sku, name, price, category) VALUES {args}")
            pct = (i / TOTAL_PRODUCTS) * 100
            print(f"  {pct:5.1f}% ({i:,}/{TOTAL_PRODUCTS:,})", end="\r")
            batch = []

    # Resto
    if batch:
        args = ",".join(
            cur.mogrify("(%s, %s, %s, %s)", row).decode() for row in batch
        )
        cur.execute(f"INSERT INTO raw_products (sku, name, price, category) VALUES {args}")

    elapsed = time.time() - start

    cur.execute("SELECT COUNT(*) FROM raw_products;")
    count = cur.fetchone()[0]

    cur.close()
    conn.close()

    print(f"\n✔ {count:,} registros insertados en raw_products ({elapsed:.1f}s)")
    print(f"✔ Tablas de Spring Batch limpiadas")
    print(f"✔ Tabla products vacía y lista")


if __name__ == "__main__":
    main()
