CREATE SCHEMA IF NOT EXISTS healthy_pets_bd_2;

DO $$
BEGIN
    CREATE TYPE healthy_pets_bd_2.rol_usuario AS ENUM ('ADMIN', 'VETERINARIO', 'RECEPCIONISTA', 'CLIENTE');
EXCEPTION
    WHEN duplicate_object THEN NULL;
END $$;

DO $$
BEGIN
    CREATE TYPE healthy_pets_bd_2.estado_cita AS ENUM ('PROGRAMADA', 'EN_CURSO', 'FINALIZADA', 'CANCELADA');
EXCEPTION
    WHEN duplicate_object THEN NULL;
END $$;

DO $$
BEGIN
    CREATE TYPE healthy_pets_bd_2.especialidad_veterinario AS ENUM (
        'CIRUGIA', 'DERMATOLOGIA', 'CARDIOLOGIA', 'RADIOLOGIA', 'ODONTOLOGIA', 'NUTRICION', 'GENERAL'
    );
EXCEPTION
    WHEN duplicate_object THEN NULL;
END $$;

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.usuarios (
    id_usuario BIGSERIAL PRIMARY KEY,
    correo VARCHAR(255) NOT NULL UNIQUE,
    contrasenia_hash VARCHAR(255) NOT NULL,
    rol healthy_pets_bd_2.rol_usuario NOT NULL,
    habilitado BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.administradores (
    id_usuario BIGINT PRIMARY KEY REFERENCES healthy_pets_bd_2.usuarios(id_usuario) ON DELETE CASCADE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.recepcionistas (
    id_usuario BIGINT PRIMARY KEY REFERENCES healthy_pets_bd_2.usuarios(id_usuario) ON DELETE CASCADE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    telefono VARCHAR(30)
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.veterinarios (
    id_usuario BIGINT PRIMARY KEY REFERENCES healthy_pets_bd_2.usuarios(id_usuario) ON DELETE CASCADE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    telefono VARCHAR(30),
    numero_licencia VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.veterinario_especialidades (
    id_usuario_veterinario BIGINT NOT NULL REFERENCES healthy_pets_bd_2.veterinarios(id_usuario) ON DELETE CASCADE,
    especialidad healthy_pets_bd_2.especialidad_veterinario NOT NULL,
    PRIMARY KEY (id_usuario_veterinario, especialidad)
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.clientes (
    id_usuario BIGINT PRIMARY KEY REFERENCES healthy_pets_bd_2.usuarios(id_usuario) ON DELETE CASCADE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    dni VARCHAR(8) UNIQUE,
    telefono VARCHAR(20) NOT NULL,
    direccion VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.mascotas (
    id_mascota BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    especie VARCHAR(50) NOT NULL,
    raza VARCHAR(50),
    sexo VARCHAR(10),
    fecha_nacimiento DATE,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    id_usuario_cliente BIGINT NOT NULL REFERENCES healthy_pets_bd_2.clientes(id_usuario)
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.servicios (
    id_servicio BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    descripcion TEXT,
    precio NUMERIC(10, 2) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.citas (
    id_cita BIGSERIAL PRIMARY KEY,
    motivo VARCHAR(255) NOT NULL,
    notas TEXT,
    estado healthy_pets_bd_2.estado_cita NOT NULL DEFAULT 'PROGRAMADA',
    fecha_programada TIMESTAMP NOT NULL,
    id_usuario_recepcionista BIGINT NOT NULL REFERENCES healthy_pets_bd_2.recepcionistas(id_usuario),
    id_servicio BIGINT NOT NULL REFERENCES healthy_pets_bd_2.servicios(id_servicio),
    id_mascota BIGINT NOT NULL REFERENCES healthy_pets_bd_2.mascotas(id_mascota),
    id_usuario_veterinario BIGINT NOT NULL REFERENCES healthy_pets_bd_2.veterinarios(id_usuario)
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.registros_medicos (
    id_registro_medico BIGSERIAL PRIMARY KEY,
    id_cita BIGINT NOT NULL UNIQUE REFERENCES healthy_pets_bd_2.citas(id_cita),
    fecha TIMESTAMP NOT NULL,
    diagnostico TEXT,
    peso DOUBLE PRECISION NOT NULL,
    observaciones TEXT
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.recetas (
    id_receta BIGSERIAL PRIMARY KEY,
    id_registro_medico BIGINT NOT NULL REFERENCES healthy_pets_bd_2.registros_medicos(id_registro_medico),
    numero_receta VARCHAR(20) UNIQUE,
    fecha_emision TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS healthy_pets_bd_2.items_receta (
    id_item_receta BIGSERIAL PRIMARY KEY,
    id_receta BIGINT NOT NULL REFERENCES healthy_pets_bd_2.recetas(id_receta) ON DELETE CASCADE,
    medicamento VARCHAR(150) NOT NULL,
    cantidad VARCHAR(50),
    dosis VARCHAR(100),
    indicaciones TEXT
);
