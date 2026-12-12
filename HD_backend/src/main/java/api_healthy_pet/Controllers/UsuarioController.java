package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.CambiarContraseniaRequest;
import api_healthy_pet.DTOs.request.RegistroPersonalRequest;
import api_healthy_pet.DTOs.request.RestablecerContraseniaRequest;
import api_healthy_pet.DTOs.request.UsuarioRequest;
import api_healthy_pet.DTOs.response.AuthMeResponse;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.DTOs.response.UsuarioResponse;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.AuthService;
import api_healthy_pet.Services.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final AuthService authService;

    @GetMapping
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar usuarios con filtros opcionales por rol, estado y busqueda")
    public ResponseEntity<List<UsuarioResponse>> findAll(
            @RequestParam(required = false) RolUsuario rol,
            @RequestParam(required = false) Boolean habilitado,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(usuarioService.findAll(rol, habilitado, q));
    }

    @GetMapping("/paginado")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar usuarios paginados con filtros por rol, estado y busqueda")
    public ResponseEntity<PageResponse<UsuarioResponse>> findPaged(
            @RequestParam(required = false) RolUsuario rol,
            @RequestParam(required = false) Boolean habilitado,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(usuarioService.findPaged(rol, habilitado, q, page, size));
    }

    @GetMapping("/{id}")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.findById(id));
    }

    @PostMapping
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear cuenta de personal interno (ADMIN, RECEPCIONISTA, VETERINARIO)")
    public ResponseEntity<AuthMeResponse> create(@Valid @RequestBody RegistroPersonalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerStaff(request));
    }

    @PutMapping("/{id}")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponse> update(@PathVariable Long id, @Valid @RequestBody UsuarioRequest request) {
        return ResponseEntity.ok(usuarioService.update(id, request));
    }

    @PatchMapping("/{id}/contrasenia")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> changePassword(
            @PathVariable Long id,
            @Valid @RequestBody CambiarContraseniaRequest request
    ) {
        usuarioService.changePassword(id, request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/restablecer-contrasenia")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Restablecer contrasenia de un usuario (solo ADMIN)")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody RestablecerContraseniaRequest request
    ) {
        usuarioService.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/activar")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> activate(@PathVariable Long id) {
        usuarioService.activate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        usuarioService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
