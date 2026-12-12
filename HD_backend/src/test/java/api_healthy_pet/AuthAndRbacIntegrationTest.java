package api_healthy_pet;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthAndRbacIntegrationTest extends IntegrationTestSupport {

    @Test
    void loginSuccessAndMeAndRefreshAndLogoutFlow() throws Exception {
        // 1. Login exitoso para los 3 roles
        JsonNode adminLogin = login("admin@healthypets.com", "admin123");
        String adminToken = adminLogin.get("accessToken").asString();
        String adminRefresh = adminLogin.get("refreshToken").asString();
        assertThat(adminToken).isNotBlank();
        assertThat(adminRefresh).isNotBlank();
        assertThat(adminLogin.get("usuario").get("rol").asString()).isEqualTo("ADMIN");

        String recepToken = loginToken("recepcionista@healthypets.com", "recep123");
        String vetToken = loginToken("veterinario@healthypets.com", "vet12345");
        assertThat(recepToken).isNotBlank();
        assertThat(vetToken).isNotBlank();

        // 2. /auth/me devuelve perfil, rol y permisos sin exponer hashes
        HttpResponse<String> meRes = request("GET", "/api/v1/auth/me", vetToken, null);
        assertThat(meRes.statusCode()).isEqualTo(200);
        JsonNode me = parseJson(meRes);
        assertThat(me.get("correo").asString()).isEqualTo("veterinario@healthypets.com");
        assertThat(me.get("rol").asString()).isEqualTo("VETERINARIO");
        assertThat(me.has("contraseniaHash")).isFalse();
        assertThat(me.get("permisos").isArray()).isTrue();

        // 3. Refresh token emite nuevo access + refresh token y rota el anterior
        HttpResponse<String> refreshRes = request("POST", "/api/v1/auth/refresh", null, Map.of(
                "refreshToken", adminRefresh
        ));
        assertThat(refreshRes.statusCode()).isEqualTo(200);
        JsonNode refreshed = parseJson(refreshRes);
        String rotatedAccess = refreshed.get("accessToken").asString();
        assertThat(rotatedAccess).isNotBlank();

        // Reusar el refresh token rotado debe devolver 401
        HttpResponse<String> reusedRefresh = request("POST", "/api/v1/auth/refresh", null, Map.of(
                "refreshToken", adminRefresh
        ));
        assertThat(reusedRefresh.statusCode()).isEqualTo(401);

        // 4. Logout revoca access token inmediatamente (401 al reusar)
        HttpResponse<String> logoutRes = request("POST", "/api/v1/auth/logout", rotatedAccess, Map.of(
                "refreshToken", refreshed.get("refreshToken").asString()
        ));
        assertThat(logoutRes.statusCode()).isEqualTo(204);

        HttpResponse<String> afterLogout = request("GET", "/api/v1/auth/me", rotatedAccess, null);
        assertThat(afterLogout.statusCode()).isEqualTo(401);
    }

    @Test
    void loginFailuresInactiveAndUnauthorizedAccess() throws Exception {
        // Sin token -> 401
        HttpResponse<String> noToken = request("GET", "/api/v1/auth/me", null, null);
        assertThat(noToken.statusCode()).isEqualTo(401);

        // Token invalido -> 401
        HttpResponse<String> badToken = request("GET", "/api/v1/usuarios", "invalid.jwt.token", null);
        assertThat(badToken.statusCode()).isEqualTo(401);

        // Credenciales incorrectas -> 401
        HttpResponse<String> wrongPass = request("POST", "/api/v1/auth/login", null, Map.of(
                "correo", "admin@healthypets.com",
                "contrasenia", "wrongpass"
        ));
        assertThat(wrongPass.statusCode()).isEqualTo(401);

        // Usuario inactivo -> 403 Forbidden
        HttpResponse<String> inactive = request("POST", "/api/v1/auth/login", null, Map.of(
                "correo", "inactivo@healthypets.com",
                "contrasenia", "inactivo123"
        ));
        assertThat(inactive.statusCode()).isEqualTo(403);

        // Cliente no puede autenticarse en consola interna -> 403 Forbidden
        HttpResponse<String> clientLogin = request("POST", "/api/v1/auth/login", null, Map.of(
                "correo", "carlos.cliente@healthypets.com",
                "contrasenia", "cliente123"
        ));
        assertThat(clientLogin.statusCode()).isEqualTo(403);
    }

    @Test
    void rbacMatrixAcrossRolesAndPrivilegeEscalationBlocked() throws Exception {
        String adminToken = loginToken("admin@healthypets.com", "admin123");
        String recepToken = loginToken("recepcionista@healthypets.com", "recep123");
        String vetToken = loginToken("veterinario@healthypets.com", "vet12345");

        // Dashboards por rol
        assertThat(request("GET", "/api/v1/admin/dashboard", adminToken, null).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/api/v1/admin/dashboard", recepToken, null).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/admin/dashboard", vetToken, null).statusCode()).isEqualTo(403);

        assertThat(request("GET", "/api/v1/recepcionista/dashboard", recepToken, null).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/api/v1/recepcionista/dashboard", adminToken, null).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/api/v1/recepcionista/dashboard", vetToken, null).statusCode()).isEqualTo(403);

        assertThat(request("GET", "/api/v1/veterinario/dashboard", vetToken, null).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/api/v1/veterinario/dashboard", recepToken, null).statusCode()).isEqualTo(403);

        // Registro de personal interno exclusivo ADMIN
        Map<String, Object> staffPayload = Map.of(
                "correo", "nuevo.vet.rbac@healthypets.com",
                "contrasenia", "secreto123",
                "rol", "VETERINARIO",
                "nombres", "Elena",
                "apellidos", "Rios",
                "telefono", "955444333",
                "numeroLicencia", "CMVP-9901",
                "especialidades", List.of("GENERAL")
        );
        assertThat(request("POST", "/api/v1/auth/registro", recepToken, staffPayload).statusCode()).isEqualTo(403);
        assertThat(request("POST", "/api/v1/auth/registro", vetToken, staffPayload).statusCode()).isEqualTo(403);
        assertThat(request("POST", "/api/v1/auth/registro", adminToken, staffPayload).statusCode()).isEqualTo(201);

        // Duplicado de correo -> 409 Conflict
        assertThat(request("POST", "/api/v1/auth/registro", adminToken, staffPayload).statusCode()).isEqualTo(409);

        // Gestion de usuarios bloqueada para RECEPCIONISTA y VETERINARIO
        assertThat(request("GET", "/api/v1/usuarios", recepToken, null).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/usuarios", vetToken, null).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/usuarios", adminToken, null).statusCode()).isEqualTo(200);

        // Bloqueo de escalacion de privilegios: ADMIN no puede cambiar rol via PUT /usuarios/{id}
        JsonNode users = parseJson(request("GET", "/api/v1/usuarios?rol=RECEPCIONISTA", adminToken, null));
        long recepId = users.get(0).get("idUsuario").asLong();
        HttpResponse<String> roleEsc = request("PUT", "/api/v1/usuarios/" + recepId, adminToken, Map.of(
                "correo", users.get(0).get("correo").asString(),
                "rol", "ADMIN"
        ));
        assertThat(roleEsc.statusCode()).isEqualTo(400);

        // Catalogo de servicios/vacunas: escritura solo ADMIN, lectura los 3 roles
        Map<String, Object> svcPayload = Map.of(
                "nombre", "Ecografia Abdominal",
                "descripcion", "Estudio Doppler",
                "precio", 140.00
        );
        assertThat(request("POST", "/api/v1/servicios", recepToken, svcPayload).statusCode()).isEqualTo(403);
        assertThat(request("POST", "/api/v1/servicios", vetToken, svcPayload).statusCode()).isEqualTo(403);
        assertThat(request("POST", "/api/v1/servicios", adminToken, svcPayload).statusCode()).isEqualTo(201);

        // Registros medicos / recetas: bloqueado completamente para RECEPCIONISTA (403)
        assertThat(request("GET", "/api/v1/registros-medicos", recepToken, null).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/recetas", recepToken, null).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/mascotas/1/historial-clinico", recepToken, null).statusCode()).isEqualTo(403);
    }

    @Test
    void changeOwnPasswordValidatesCurrentPassword() throws Exception {
        String adminToken = loginToken("admin@healthypets.com", "admin123");

        // Crear usuario temporal para probar cambio de contrasenia sin afectar admin
        HttpResponse<String> createdRes = request("POST", "/api/v1/auth/registro", adminToken, Map.of(
                "correo", "pass.test@healthypets.com",
                "contrasenia", "inicial123",
                "rol", "RECEPCIONISTA",
                "nombres", "Test",
                "apellidos", "Password",
                "telefono", "911222333"
        ));
        assertThat(createdRes.statusCode()).isEqualTo(201);

        String userToken = loginToken("pass.test@healthypets.com", "inicial123");

        // Contrasenia actual incorrecta -> 400
        HttpResponse<String> badCurrent = request("PATCH", "/api/v1/auth/cambiar-contrasenia", userToken, Map.of(
                "contraseniaActual", "incorrecta",
                "nuevaContrasenia", "nueva1234"
        ));
        assertThat(badCurrent.statusCode()).isEqualTo(400);

        // Cambio exitoso -> 204
        HttpResponse<String> okChange = request("PATCH", "/api/v1/auth/cambiar-contrasenia", userToken, Map.of(
                "contraseniaActual", "inicial123",
                "nuevaContrasenia", "nueva1234"
        ));
        assertThat(okChange.statusCode()).isEqualTo(204);

        // Login con nueva contrasenia funciona
        assertThat(loginToken("pass.test@healthypets.com", "nueva1234")).isNotBlank();
    }
}
