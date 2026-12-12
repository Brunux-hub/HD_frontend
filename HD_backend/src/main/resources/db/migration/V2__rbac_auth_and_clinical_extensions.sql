ALTER TYPE healthy_pets_bd_2.estado_cita ADD VALUE IF NOT EXISTS 'CONFIRMADA';
ALTER TYPE healthy_pets_bd_2.estado_cita ADD VALUE IF NOT EXISTS 'EN_ESPERA';

ALTER TABLE healthy_pets_bd_2.citas
    ADD COLUMN IF NOT EXISTS duracion_minutos INTEGER NOT NULL DEFAULT 30,
    ADD COLUMN IF NOT EXISTS fecha_llegada TIMESTAMP;

ALTER TABLE healthy_pets_bd_2.registros_medicos
    ADD COLUMN IF NOT EXISTS motivo_consulta TEXT,
    ADD COLUMN IF NOT EXISTS sintomas TEXT,
    ADD COLUMN IF NOT EXISTS tratamiento TEXT,
    ADD COLUMN IF NOT EXISTS temperatura DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS frecuencia_cardiaca INTEGER,
    ADD COLUMN IF NOT EXISTS frecuencia_respiratoria INTEGER;

ALTER TABLE healthy_pets_bd_2.recetas
    ADD COLUMN IF NOT EXISTS indicaciones_generales TEXT;

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.refresh_tokens (
    id_refresh_token BIGSERIAL PRIMARY KEY,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    id_usuario BIGINT NOT NULL REFERENCES healthy_pets_bd_2.usuarios(id_usuario) ON DELETE CASCADE,
    expira_en TIMESTAMP NOT NULL,
    revocado BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_usuario
    ON healthy_pets_bd_2.refresh_tokens(id_usuario, revocado);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.revoked_tokens (
    jti VARCHAR(64) PRIMARY KEY,
    id_usuario BIGINT NOT NULL,
    expira_en TIMESTAMP NOT NULL,
    revocado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.vacunas (
    id_vacuna BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL UNIQUE,
    descripcion TEXT,
    fabricante VARCHAR(100),
    dosis_requeridas INTEGER NOT NULL DEFAULT 1,
    dias_refuerzo INTEGER,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.vacunaciones (
    id_vacunacion BIGSERIAL PRIMARY KEY,
    id_mascota BIGINT NOT NULL REFERENCES healthy_pets_bd_2.mascotas(id_mascota),
    id_vacuna BIGINT NOT NULL REFERENCES healthy_pets_bd_2.vacunas(id_vacuna),
    id_usuario_veterinario BIGINT NOT NULL REFERENCES healthy_pets_bd_2.veterinarios(id_usuario),
    id_registro_medico BIGINT REFERENCES healthy_pets_bd_2.registros_medicos(id_registro_medico),
    fecha_aplicacion DATE NOT NULL,
    proxima_dosis DATE,
    lote VARCHAR(60),
    observaciones TEXT
);

CREATE INDEX IF NOT EXISTS idx_citas_vet_fecha
    ON healthy_pets_bd_2.citas(id_usuario_veterinario, fecha_programada);

CREATE INDEX IF NOT EXISTS idx_citas_mascota_fecha
    ON healthy_pets_bd_2.citas(id_mascota, fecha_programada);

CREATE INDEX IF NOT EXISTS idx_vacunaciones_mascota
    ON healthy_pets_bd_2.vacunaciones(id_mascota, fecha_aplicacion DESC);
