package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.VacunacionRequest;
import api_healthy_pet.DTOs.response.VacunacionResponse;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.VacunacionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Vacunaciones")
public class VacunacionController {

    private final VacunacionService vacunacionService;

    @GetMapping("/vacunaciones")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    public ResponseEntity<List<VacunacionResponse>> findAll() {
        return ResponseEntity.ok(vacunacionService.findAll());
    }

    @GetMapping("/vacunaciones/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    public ResponseEntity<VacunacionResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(vacunacionService.findById(id));
    }

    @GetMapping("/mascotas/{idMascota}/vacunaciones")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    public ResponseEntity<List<VacunacionResponse>> findByMascota(@PathVariable Long idMascota) {
        return ResponseEntity.ok(vacunacionService.findByMascota(idMascota));
    }

    @PostMapping("/vacunaciones")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    public ResponseEntity<VacunacionResponse> create(@Valid @RequestBody VacunacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vacunacionService.create(request));
    }

    @PutMapping("/vacunaciones/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    public ResponseEntity<VacunacionResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody VacunacionRequest request
    ) {
        return ResponseEntity.ok(vacunacionService.update(id, request));
    }
}
