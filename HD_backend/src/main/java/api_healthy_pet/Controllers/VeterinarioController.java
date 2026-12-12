package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.VeterinarioRequest;
import api_healthy_pet.DTOs.response.VeterinarioDisponibilidadResponse;
import api_healthy_pet.DTOs.response.VeterinarioResponse;
import api_healthy_pet.Enums.EspecialidadVeterinario;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.VeterinarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/veterinarios")
@RequiredArgsConstructor
@Tag(name = "Veterinarios")
public class VeterinarioController {

    private final VeterinarioService veterinarioService;

    @GetMapping
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<List<VeterinarioResponse>> findAll() {
        return ResponseEntity.ok(veterinarioService.findAll());
    }

    @GetMapping("/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<VeterinarioResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(veterinarioService.findById(id));
    }

    @GetMapping("/disponibilidad")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    @Operation(summary = "Consultar disponibilidad horaria de veterinarios activos por fecha")
    public ResponseEntity<List<VeterinarioDisponibilidadResponse>> findDisponibilidadTodos(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Integer duracionMinutos,
            @RequestParam(required = false) EspecialidadVeterinario especialidad
    ) {
        return ResponseEntity.ok(veterinarioService.findDisponibilidadTodos(fecha, duracionMinutos, especialidad));
    }

    @GetMapping("/{id}/disponibilidad")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    @Operation(summary = "Consultar disponibilidad horaria de un veterinario especifico por fecha")
    public ResponseEntity<VeterinarioDisponibilidadResponse> getDisponibilidad(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Integer duracionMinutos
    ) {
        return ResponseEntity.ok(veterinarioService.getDisponibilidad(id, fecha, duracionMinutos));
    }

    @PostMapping
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VeterinarioResponse> create(@Valid @RequestBody VeterinarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(veterinarioService.create(request));
    }

    @PutMapping("/{id}")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VeterinarioResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody VeterinarioRequest request
    ) {
        return ResponseEntity.ok(veterinarioService.update(id, request));
    }
}
