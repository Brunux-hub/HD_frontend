package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.ServicioRequest;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.DTOs.response.ServicioResponse;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.ServicioService;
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
@RequestMapping("/api/v1/servicios")
@RequiredArgsConstructor
@Tag(name = "Servicios")
public class ServicioController {

    private final ServicioService servicioService;

    @GetMapping
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<List<ServicioResponse>> findAll(
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(servicioService.findAll(activo, q));
    }

    @GetMapping("/paginado")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<PageResponse<ServicioResponse>> findPaged(
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(servicioService.findPaged(activo, q, page, size));
    }

    @GetMapping("/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<ServicioResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(servicioService.findById(id));
    }

    @PostMapping
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ServicioResponse> create(@Valid @RequestBody ServicioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicioService.create(request));
    }

    @PutMapping("/{id}")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ServicioResponse> update(@PathVariable Long id, @Valid @RequestBody ServicioRequest request) {
        return ResponseEntity.ok(servicioService.update(id, request));
    }

    @PatchMapping("/{id}/activar")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> activate(@PathVariable Long id) {
        servicioService.activate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        servicioService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
