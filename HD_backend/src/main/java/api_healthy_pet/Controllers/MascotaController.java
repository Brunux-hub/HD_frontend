package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.MascotaRequest;
import api_healthy_pet.DTOs.response.MascotaResponse;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.MascotaService;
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
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Mascotas")
public class MascotaController {

    private final MascotaService mascotaService;

    @GetMapping("/mascotas")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    @Operation(summary = "Listar y buscar mascotas por nombre, especie, propietario o estado")
    public ResponseEntity<List<MascotaResponse>> findAll(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String especie,
            @RequestParam(required = false) Long idCliente,
            @RequestParam(required = false) Boolean activo
    ) {
        return ResponseEntity.ok(mascotaService.findAll(q, especie, idCliente, activo));
    }

    @GetMapping("/mascotas/paginado")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<PageResponse<MascotaResponse>> findPaged(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String especie,
            @RequestParam(required = false) Long idCliente,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(mascotaService.findPaged(q, especie, idCliente, activo, page, size));
    }

    @GetMapping("/mascotas/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<MascotaResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(mascotaService.findById(id));
    }

    @PostMapping("/mascotas")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<MascotaResponse> create(@Valid @RequestBody MascotaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mascotaService.create(request));
    }

    @PutMapping("/mascotas/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<MascotaResponse> update(@PathVariable Long id, @Valid @RequestBody MascotaRequest request) {
        return ResponseEntity.ok(mascotaService.update(id, request));
    }

    @PatchMapping("/mascotas/{id}/activar")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<Void> activate(@PathVariable Long id) {
        mascotaService.activate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/mascotas/{id}/desactivar")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        mascotaService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/clientes/{idCliente}/mascotas")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<List<MascotaResponse>> findByCliente(@PathVariable Long idCliente) {
        return ResponseEntity.ok(mascotaService.findByCliente(idCliente));
    }
}
