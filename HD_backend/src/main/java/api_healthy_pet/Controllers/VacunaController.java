package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.VacunaRequest;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.DTOs.response.VacunaResponse;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.VacunaService;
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
@RequestMapping("/api/v1/vacunas")
@RequiredArgsConstructor
@Tag(name = "Vacunas")
public class VacunaController {

    private final VacunaService vacunaService;

    @GetMapping
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<List<VacunaResponse>> findAll(
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(vacunaService.findAll(activo, q));
    }

    @GetMapping("/paginado")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<PageResponse<VacunaResponse>> findPaged(
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(vacunaService.findPaged(activo, q, page, size));
    }

    @GetMapping("/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<VacunaResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(vacunaService.findById(id));
    }

    @PostMapping
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VacunaResponse> create(@Valid @RequestBody VacunaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vacunaService.create(request));
    }

    @PutMapping("/{id}")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VacunaResponse> update(@PathVariable Long id, @Valid @RequestBody VacunaRequest request) {
        return ResponseEntity.ok(vacunaService.update(id, request));
    }

    @PatchMapping("/{id}/activar")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> activate(@PathVariable Long id) {
        vacunaService.activate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        vacunaService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
