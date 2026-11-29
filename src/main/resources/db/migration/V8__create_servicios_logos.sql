CREATE TABLE IF NOT EXISTS servicios_logos (
    id_servicio INT PRIMARY KEY,
    nombre_servicio VARCHAR(255),
    imagen_bytes BYTEA,
    content_type VARCHAR(100) DEFAULT 'image/png',
    url_origen VARCHAR(500),
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_servicios_logos_id ON servicios_logos(id_servicio);
