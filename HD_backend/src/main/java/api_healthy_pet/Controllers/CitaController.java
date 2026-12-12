package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.CitaEstadoRequest;
import api_healthy_pet.DTOs.request.CitaReprogramarRequest;
import api_healthy_pet.DTOs.request.CitaRequest;
import api_healthy_pet.DTOs.response.CitaResponse;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.Enums.EstadoCita;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Citas")
public class CitaController {

    private final CitaService citaService;

    @GetMapping("/citas")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    @Operation(summary = "Listar citas con filtros por estado, fecha, rango, veterinario, mascota y busqueda")
    public ResponseEntity<List<CitaResponse>> findAll(
            @RequestParam(required = false) EstadoCita estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long idVeterinario,
            @RequestParam(required = false) Long idMascota,
            @RequestParam(required = false) Long idCliente,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(citaService.findAll(estado, fecha, desde, hasta, idVeterinario, idMascota, idCliente, q));
    }

    @GetMapping("/citas/paginado")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<PageResponse<CitaResponse>> findPaged(
            @RequestParam(required = false) EstadoCita estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long idVeterinario,
            @RequestParam(required = false) Long idMascota,
            @RequestParam(required = false) Long idCliente,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                citaService.findPaged(estado, fecha, desde, hasta, idVeterinario, idMascota, idCliente, q, page, size)
        );
    }

    @GetMapping("/citas/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<CitaResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(citaService.findById(id));
    }

    @PostMapping("/citas")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<CitaResponse> create(@Valid @RequestBody CitaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(citaService.create(request));
    }

    @PutMapping("/citas/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<CitaResponse> update(@PathVariable Long id, @Valid @RequestBody CitaRequest request) {
        return ResponseEntity.ok(citaService.update(id, request));
    }

    @PatchMapping("/citas/{id}/reprogramar")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    @Operation(summary = "Reprogramar fecha/hora y opcionalmente veterinario validando disponibilidad")
    public ResponseEntity<CitaResponse> reprogramar(
            @PathVariable Long id,
            @Valid @RequestBody CitaReprogramarRequest request
    ) {
        return ResponseEntity.ok(citaService.reprogramar(id, request));
    }

    @PatchMapping("/citas/{id}/confirmar")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<CitaResponse> confirmar(@PathVariable Long id) {
        CitaEstadoRequest req = new CitaEstadoRequest();
        req.setEstado(EstadoCita.CONFIRMADA);
        return ResponseEntity.ok(citaService.changeEstado(id, req));
    }

    @PatchMapping("/citas/{id}/en-espera")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<CitaResponse> marcarEnEspera(@PathVariable Long id) {
        CitaEstadoRequest req = new CitaEstadoRequest();
        req.setEstado(EstadoCita.EN_ESPERA);
        return ResponseEntity.ok(citaService.changeEstado(id, req));
    }

    @PatchMapping("/citas/{id}/cancelar")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<CitaResponse> cancelar(@PathVariable Long id) {
        CitaEstadoRequest req = new CitaEstadoRequest();
        req.setEstado(EstadoCita.CANCELADA);
        return ResponseEntity.ok(citaService.changeEstado(id, req));
    }

    @PatchMapping("/citas/{id}/iniciar-atencion")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    public ResponseEntity<CitaResponse> iniciarAtencion(@PathVariable Long id) {
        CitaEstadoRequest req = new CitaEstadoRequest();
        req.setEstado(EstadoCita.EN_CURSO);
        return ResponseEntity.ok(citaService.changeEstado(id, req));
    }

    @PatchMapping("/citas/{id}/completar")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    public ResponseEntity<CitaResponse> completar(@PathVariable Long id) {
        CitaEstadoRequest req = new CitaEstadoRequest();
        req.setEstado(EstadoCita.FINALIZADA);
        return ResponseEntity.ok(citaService.changeEstado(id, req));
    }

    @PatchMapping("/citas/{id}/estado")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<CitaResponse> changeEstado(
            @PathVariable Long id,
            @Valid @RequestBody CitaEstadoRequest request
    ) {
        return ResponseEntity.ok(citaService.changeEstado(id, request));
    }

    @GetMapping("/citas/mis-citas")
    @AuthorizeRoles(RolUsuario.VETERINARIO)
    @PreAuthorize("hasRole('VETERINARIO')")
    public ResponseEntity<List<CitaResponse>> findMine(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) EstadoCita estado
    ) {
        return ResponseEntity.ok(citaService.findMine(fecha, desde, hasta, estado));
    }

    @GetMapping("/veterinarios/{idVeterinario}/citas")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<List<CitaResponse>> findByVeterinario(
            @PathVariable Long idVeterinario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) EstadoCita estado
    ) {
        return ResponseEntity.ok(citaService.findByVeterinario(idVeterinario, fecha, desde, hasta, estado));
    }

    @GetMapping("/clientes/{idCliente}/citas")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<List<CitaResponse>> findByCliente(@PathVariable Long idCliente) {
        return ResponseEntity.ok(citaService.findByCliente(idCliente));
    }
}
