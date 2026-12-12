package api_healthy_pet;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RoleFlowsIntegrationTest extends IntegrationTestSupport {

    @Test
    void adminDashboardAndCatalogAndUserManagementFlow() throws Exception {
        String adminToken = loginToken("admin@healthypets.com", "admin123");

        // Dashboard admin
        HttpResponse<String> dashRes = request("GET", "/api/v1/admin/dashboard", adminToken, null);
        assertThat(dashRes.statusCode()).isEqualTo(200);
        JsonNode dash = parseJson(dashRes);
        assertThat(dash.get("usuariosPorRol").get("ADMIN").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(dash.get("usuariosPorRol").get("VETERINARIO").asLong()).isGreaterThanOrEqualTo(2);
        assertThat(dash.get("ingresosHistoricos").decimalValue()).isPositive();

        // Paginacion de usuarios y filtro
        HttpResponse<String> pagedUsers = request("GET", "/api/v1/usuarios/paginado?rol=VETERINARIO&page=0&size=5", adminToken, null);
        assertThat(pagedUsers.statusCode()).isEqualTo(200);
        assertThat(parseJson(pagedUsers).get("content").size()).isGreaterThanOrEqualTo(2);

        // Crear vacuna y consultar
        HttpResponse<String> vacRes = request("POST", "/api/v1/vacunas", adminToken, Map.of(
                "nombre", "Vacuna Bordetella Flow",
                "descripcion", "Tos de las perreras",
                "fabricante", "Zoetis",
                "dosisRequeridas", 1,
                "diasRefuerzo", 365
        ));
        assertThat(vacRes.statusCode()).isEqualTo(201);

        // Auto-desactivacion de admin bloqueada -> 400
        JsonNode me = parseJson(request("GET", "/api/v1/auth/me", adminToken, null));
        long adminId = me.get("idUsuario").asLong();
        assertThat(request("PATCH", "/api/v1/usuarios/" + adminId + "/desactivar", adminToken, null).statusCode())
                .isEqualTo(400);
    }

    @Test
    void receptionistFlowClientPetAvailabilityScheduleConflictAndTransitions() throws Exception {
        String recepToken = loginToken("recepcionista@healthypets.com", "recep123");
        String vetToken = loginToken("veterinario@healthypets.com", "vet12345");

        // 1. Registrar nuevo cliente (sin contrasenia manual) y buscar por DNI
        String uniqueDni = "79887766";
        HttpResponse<String> clientRes = request("POST", "/api/v1/clientes", recepToken, Map.of(
                "correo", "mariana.lopez@example.com",
                "nombres", "Mariana",
                "apellidos", "Lopez",
                "dni", uniqueDni,
                "telefono", "944555666",
                "direccion", "Av. Javier Prado 500"
        ));
        assertThat(clientRes.statusCode()).isEqualTo(201);
        long clienteId = parseJson(clientRes).get("idUsuario").asLong();

        // Veterinario no puede crear ni editar clientes -> 403
        assertThat(request("POST", "/api/v1/clientes", vetToken, Map.of(
                "correo", "bloqueado@example.com",
                "nombres", "Bloqueado",
                "apellidos", "Vet",
                "dni", "70001112",
                "telefono", "900000000",
                "direccion", "Calle 1"
        )).statusCode()).isEqualTo(403);

        // Buscar por DNI
        HttpResponse<String> byDni = request("GET", "/api/v1/clientes/dni/" + uniqueDni, recepToken, null);
        assertThat(byDni.statusCode()).isEqualTo(200);
        assertThat(parseJson(byDni).get("nombres").asString()).isEqualTo("Mariana");

        // 2. Registrar mascota para ese cliente
        HttpResponse<String> petRes = request("POST", "/api/v1/mascotas", recepToken, Map.of(
                "nombre", "Kira",
                "especie", "Perro",
                "raza", "Golden",
                "sexo", "Hembra",
                "fechaNacimiento", "2023-03-15",
                "idUsuarioCliente", clienteId
        ));
        assertThat(petRes.statusCode()).isEqualTo(201);
        long mascotaId = parseJson(petRes).get("idMascota").asLong();

        // 3. Consultar disponibilidad de veterinarios
        LocalDate targetDay = LocalDate.now().plusDays(3);
        HttpResponse<String> dispRes = request(
                "GET",
                "/api/v1/veterinarios/disponibilidad?fecha=" + targetDay + "&duracionMinutos=30",
                recepToken,
                null
        );
        assertThat(dispRes.statusCode()).isEqualTo(200);
        JsonNode dispList = parseJson(dispRes);
        assertThat(dispList.size()).isGreaterThanOrEqualTo(1);
        long vetId = dispList.get(0).get("idUsuario").asLong();

        // Obtener un servicio activo
        long servicioId = parseJson(request("GET", "/api/v1/servicios?activo=true", recepToken, null))
                .get(0).get("idServicio").asLong();

        // 4. Crear cita -> 201 (autocompleta idUsuarioRecepcionista)
        LocalDateTime slot = targetDay.atTime(15, 0);
        HttpResponse<String> citaRes = request("POST", "/api/v1/citas", recepToken, Map.of(
                "motivo", "Chequeo general Kira",
                "fechaProgramada", slot.toString(),
                "duracionMinutos", 30,
                "idServicio", servicioId,
                "idMascota", mascotaId,
                "idUsuarioVeterinario", vetId
        ));
        assertThat(citaRes.statusCode()).isEqualTo(201);
        long citaId = parseJson(citaRes).get("idCita").asLong();

        // 5. Choque de horario en el mismo rango -> 409 Conflict
        HttpResponse<String> conflictRes = request("POST", "/api/v1/citas", recepToken, Map.of(
                "motivo", "Otra cita superpuesta",
                "fechaProgramada", slot.plusMinutes(15).toString(),
                "duracionMinutos", 30,
                "idServicio", servicioId,
                "idMascota", 1,
                "idUsuarioVeterinario", vetId
        ));
        assertThat(conflictRes.statusCode()).isEqualTo(409);

        // 6. Confirmar -> En espera -> Reprogramar bloqueado si ya esta en espera -> Cancelar
        assertThat(request("PATCH", "/api/v1/citas/" + citaId + "/confirmar", recepToken, null).statusCode())
                .isEqualTo(200);
        assertThat(request("PATCH", "/api/v1/citas/" + citaId + "/en-espera", recepToken, null).statusCode())
                .isEqualTo(200);

        // Recepcionista NO puede iniciar atencion clinica -> 403
        assertThat(request("PATCH", "/api/v1/citas/" + citaId + "/iniciar-atencion", recepToken, null).statusCode())
                .isEqualTo(403);

        // Cancelar cita -> 200; cancelar otra vez -> 400 transicion invalida
        assertThat(request("PATCH", "/api/v1/citas/" + citaId + "/cancelar", recepToken, null).statusCode())
                .isEqualTo(200);
        assertThat(request("PATCH", "/api/v1/citas/" + citaId + "/cancelar", recepToken, null).statusCode())
                .isEqualTo(400);

        // ID inexistente -> 404
        assertThat(request("GET", "/api/v1/citas/999999", recepToken, null).statusCode()).isEqualTo(404);
    }

    @Test
    void veterinarianClinicalFlowAndOwnershipEnforcement() throws Exception {
        String recepToken = loginToken("recepcionista@healthypets.com", "recep123");
        String vet1Token = loginToken("veterinario@healthypets.com", "vet12345");
        String vet2Token = loginToken("veterinario2@healthypets.com", "vet12345");

        long vet1Id = parseJson(request("GET", "/api/v1/auth/me", vet1Token, null)).get("idUsuario").asLong();
        long vet2Id = parseJson(request("GET", "/api/v1/auth/me", vet2Token, null)).get("idUsuario").asLong();
        long servicioId = parseJson(request("GET", "/api/v1/servicios?activo=true", vet1Token, null))
                .get(0).get("idServicio").asLong();
        long vacunaId = parseJson(request("GET", "/api/v1/vacunas?activo=true", vet1Token, null))
                .get(0).get("idVacuna").asLong();

        // Recepcionista agenda una cita para vet1 con mascota 1 (Max)
        LocalDateTime fechaCita = LocalDate.now().plusDays(4).atTime(11, 0);
        HttpResponse<String> citaRes = request("POST", "/api/v1/citas", recepToken, Map.of(
                "motivo", "Control respiratorio",
                "fechaProgramada", fechaCita.toString(),
                "duracionMinutos", 30,
                "idServicio", servicioId,
                "idMascota", 1,
                "idUsuarioVeterinario", vet1Id
        ));
        assertThat(citaRes.statusCode()).isEqualTo(201);
        long citaId = parseJson(citaRes).get("idCita").asLong();

        // Vet2 NO puede ver citas ni dashboard de Vet1 -> 403
        assertThat(request("GET", "/api/v1/veterinarios/" + vet1Id + "/citas", vet2Token, null).statusCode())
                .isEqualTo(403);
        assertThat(request("GET", "/api/v1/veterinario/dashboard?idVeterinario=" + vet1Id, vet2Token, null).statusCode())
                .isEqualTo(403);
        assertThat(request("PATCH", "/api/v1/citas/" + citaId + "/iniciar-atencion", vet2Token, null).statusCode())
                .isEqualTo(403);

        // Vet1 inicia atencion clinica -> 200 (EN_CURSO)
        HttpResponse<String> startRes = request("PATCH", "/api/v1/citas/" + citaId + "/iniciar-atencion", vet1Token, null);
        assertThat(startRes.statusCode()).isEqualTo(200);
        assertThat(parseJson(startRes).get("estado").asString()).isEqualTo("EN_CURSO");

        // Vet1 crea registro medico completo -> 201
        HttpResponse<String> regRes = request("POST", "/api/v1/registros-medicos", vet1Token, Map.of(
                "idCita", citaId,
                "motivoConsulta", "Tos leve matutina",
                "sintomas", "Estornudos ocasionales",
                "diagnostico", "Traqueobronquitis leve",
                "tratamiento", "Jarabe mucolitico y reposo",
                "peso", 12.8,
                "temperatura", 38.6,
                "frecuenciaCardiaca", 92,
                "frecuenciaRespiratoria", 26,
                "observaciones", "Control en 7 dias"
        ));
        assertThat(regRes.statusCode()).isEqualTo(201);
        long regId = parseJson(regRes).get("idRegistroMedico").asLong();

        // Vet2 NO puede editar el registro medico de Vet1 -> 403
        assertThat(request("PUT", "/api/v1/registros-medicos/" + regId, vet2Token, Map.of(
                "idCita", citaId,
                "diagnostico", "Alterado",
                "peso", 13.0
        )).statusCode()).isEqualTo(403);

        // Vet1 emite receta con items -> 201
        HttpResponse<String> recRes = request("POST", "/api/v1/recetas", vet1Token, Map.of(
                "idRegistroMedico", regId,
                "indicacionesGenerales", "Evitar ejercicio intenso por 5 dias",
                "items", List.of(Map.of(
                        "medicamento", "Bromhexina Jarabe",
                        "cantidad", "1 frasco",
                        "dosis", "5 ml cada 12h",
                        "indicaciones", "Por 5 dias"
                ))
        ));
        assertThat(recRes.statusCode()).isEqualTo(201);
        assertThat(parseJson(recRes).get("items").size()).isEqualTo(1);

        // Vet1 registra vacunacion -> 201
        HttpResponse<String> vacAppRes = request("POST", "/api/v1/vacunaciones", vet1Token, Map.of(
                "idMascota", 1,
                "idVacuna", vacunaId,
                "idRegistroMedico", regId,
                "lote", "LOT-VET1-99",
                "observaciones", "Aplicada sin novedad"
        ));
        assertThat(vacAppRes.statusCode()).isEqualTo(201);

        // Vet1 completa la cita -> 200 (FINALIZADA)
        HttpResponse<String> doneRes = request("PATCH", "/api/v1/citas/" + citaId + "/completar", vet1Token, null);
        assertThat(doneRes.statusCode()).isEqualTo(200);
        assertThat(parseJson(doneRes).get("estado").asString()).isEqualTo("FINALIZADA");

        // Vet2 SI puede leer el historial clinico completo de la mascota para atencion medica -> 200
        HttpResponse<String> histRes = request("GET", "/api/v1/mascotas/1/historial-clinico", vet2Token, null);
        assertThat(histRes.statusCode()).isEqualTo(200);
        JsonNode hist = parseJson(histRes);
        assertThat(hist.get("totalConsultas").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(hist.get("totalVacunaciones").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(hist.get("ultimoPeso").asDouble()).isEqualTo(12.8);

        // Vet2 tiene su propio dashboard clinico
        HttpResponse<String> vet2Dash = request("GET", "/api/v1/veterinario/dashboard", vet2Token, null);
        assertThat(vet2Dash.statusCode()).isEqualTo(200);
        assertThat(parseJson(vet2Dash).get("idUsuarioVeterinario").asLong()).isEqualTo(vet2Id);
    }
}
