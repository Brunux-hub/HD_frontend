package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.CambiarContraseniaRequest;
import api_healthy_pet.DTOs.request.LoginRequest;
import api_healthy_pet.DTOs.request.LogoutRequest;
import api_healthy_pet.DTOs.request.RefreshTokenRequest;
import api_healthy_pet.DTOs.request.RegistroPersonalRequest;
import api_healthy_pet.DTOs.response.AuthMeResponse;
import api_healthy_pet.DTOs.response.AuthResponse;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesion y obtener access + refresh token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar access token usando un refresh token valido")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Cerrar sesion e invalidar tokens activos")
    public ResponseEntity<Void> logout(
            HttpServletRequest httpRequest,
            @RequestBody(required = false) LogoutRequest request
    ) {
        authService.logout(httpRequest, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener perfil autenticado, rol y permisos")
    public ResponseEntity<AuthMeResponse> me() {
        return ResponseEntity.ok(authService.getCurrentUser());
    }

    @PatchMapping("/cambiar-contrasenia")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Cambiar la contrasenia del usuario autenticado validando la actual")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody CambiarContraseniaRequest request) {
        authService.changeOwnPassword(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/registro")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Registrar un nuevo usuario interno (ADMIN, RECEPCIONISTA o VETERINARIO)")
    public ResponseEntity<AuthMeResponse> registerStaff(@Valid @RequestBody RegistroPersonalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerStaff(request));
    }
}
