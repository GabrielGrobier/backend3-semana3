CREATE TABLE IF NOT EXISTS trip_processed (
    id BIGINT PRIMARY KEY,
    vehiculo VARCHAR(50) NOT NULL,
    conductor VARCHAR(100) NOT NULL,
    kilometros NUMERIC(10,2) NOT NULL,
    minutos INTEGER NOT NULL,
    combustible NUMERIC(10,2) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    velocidad_promedio NUMERIC(10,2) NOT NULL,
    rendimiento_combustible NUMERIC(10,2) NOT NULL
);
