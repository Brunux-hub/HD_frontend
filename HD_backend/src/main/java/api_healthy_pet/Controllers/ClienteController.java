package api_healthy_pet.Controllers;

import api_healthy_pet.Configuration.AuthorizeRoles;
import api_healthy_pet.DTOs.request.ClienteRequest;
import api_healthy_pet.DTOs.response.ClienteResponse;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Services.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/clientes")
@RequiredArgsConstructor
@Tag(name = "Clientes")
public class ClienteController {

    private final ClienteService clienteService;

    @GetMapping
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    @Operation(summary = "Listar y buscar clientes por nombre, DNI o telefono")
    public ResponseEntity<List<ClienteResponse>> findAll(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String dni,
            @RequestParam(required = false) String telefono
    ) {
        return ResponseEntity.ok(clienteService.findAll(q, dni, telefono));
    }

    @GetMapping("/paginado")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<PageResponse<ClienteResponse>> findPaged(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String dni,
            @RequestParam(required = false) String telefono,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(clienteService.findPaged(q, dni, telefono, page, size));
    }

    @GetMapping("/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<ClienteResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.findById(id));
    }

    @GetMapping("/dni/{dni}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA, RolUsuario.VETERINARIO})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')")
    public ResponseEntity<ClienteResponse> findByDni(@PathVariable String dni) {
        return ResponseEntity.ok(clienteService.findByDni(dni));
    }

    @PostMapping
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<ClienteResponse> create(@Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.create(request));
    }

    @PutMapping("/{id}")
    @AuthorizeRoles({RolUsuario.ADMIN, RolUsuario.RECEPCIONISTA})
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public ResponseEntity<ClienteResponse> update(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(clienteService.update(id, request));
    }
}
