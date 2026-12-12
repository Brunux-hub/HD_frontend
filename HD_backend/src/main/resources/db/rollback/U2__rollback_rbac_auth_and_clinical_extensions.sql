DROP INDEX IF EXISTS healthy_pets_bd_2.idx_vacunaciones_mascota;
DROP INDEX IF EXISTS healthy_pets_bd_2.idx_citas_mascota_fecha;
DROP INDEX IF EXISTS healthy_pets_bd_2.idx_citas_vet_fecha;
DROP INDEX IF EXISTS healthy_pets_bd_2.idx_refresh_tokens_usuario;

DROP TABLE IF EXISTS healthy_pets_bd_2.vacunaciones;
DROP TABLE IF EXISTS healthy_pets_bd_2.vacunas;
DROP TABLE IF EXISTS healthy_pets_bd_2.revoked_tokens;
DROP TABLE IF EXISTS healthy_pets_bd_2.refresh_tokens;

ALTER TABLE healthy_pets_bd_2.recetas
    DROP COLUMN IF EXISTS indicaciones_generales;

ALTER TABLE healthy_pets_bd_2.registros_medicos
    DROP COLUMN IF EXISTS frecuencia_respiratoria,
    DROP COLUMN IF EXISTS frecuencia_cardiaca,
    DROP COLUMN IF EXISTS temperatura,
    DROP COLUMN IF EXISTS tratamiento,
    DROP COLUMN IF EXISTS sintomas,
    DROP COLUMN IF EXISTS motivo_consulta;

ALTER TABLE healthy_pets_bd_2.citas
    DROP COLUMN IF EXISTS fecha_llegada,
    DROP COLUMN IF EXISTS duracion_minutos;
