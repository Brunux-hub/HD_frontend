package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.response.AdminDashboardResponse;
import api_healthy_pet.DTOs.response.RecepcionistaDashboardResponse;
import api_healthy_pet.DTOs.response.VeterinarioDashboardResponse;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Dashboards")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/admin/dashboard")
    @AuthorizeRoles(RolUsuario.ADMIN)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Metricas globales e ingresos para la vista de administrador")
    public ResponseEntity<AdminDashboardResponse> adminDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        return ResponseEntity.ok(dashboardService.getAdminDashboard(fecha));
    }

    @GetMapping("/recepcionista/dashboard")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    @Operation(summary = "Agenda del dia y estado de llegadas para la vista de recepcionista")
    public ResponseEntity<RecepcionistaDashboardResponse> recepcionistaDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        return ResponseEntity.ok(dashboardService.getRecepcionistaDashboard(fecha));
    }

    @GetMapping("/veterinario/dashboard")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Agenda clinica del dia y proximas citas para la vista de veterinario")
    public ResponseEntity<VeterinarioDashboardResponse> veterinarioDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Long idVeterinario
    ) {
        return ResponseEntity.ok(dashboardService.getVeterinarioDashboard(fecha, idVeterinario));
    }
}
