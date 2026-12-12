package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.ClienteRequest;
import api_healthy_pet.DTOs.response.ClienteResponse;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.Entities.Cliente;
import api_healthy_pet.Entities.Usuario;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.DuplicateResourceException;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.ClienteMapper;
import api_healthy_pet.Repositories.ClienteRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ClienteMapper clienteMapper;
    private final AccountServiceSupport accountServiceSupport;
    private final CurrentUserService currentUserService;

    public List<ClienteResponse> findAll(String q, String dni, String telefono) {
        return clienteRepository.findAll(buildSpec(q, dni, telefono), Sort.by(Sort.Direction.ASC, "idUsuario"))
                .stream()
                .map(clienteMapper::toResponse)
                .toList();
    }

    public PageResponse<ClienteResponse> findPaged(String q, String dni, String telefono, int page, int size) {
        Page<ClienteResponse> result = clienteRepository
                .findAll(buildSpec(q, dni, telefono), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.ASC, "idUsuario")))
                .map(clienteMapper::toResponse);
        return PageResponse.from(result);
    }

    public ClienteResponse findById(Long idUsuario) {
        Cliente cliente = getCliente(idUsuario);
        validateClienteAccess(cliente.getIdUsuario());
        return clienteMapper.toResponse(cliente);
    }

    public ClienteResponse findByDni(String dni) {
        Cliente cliente = clienteRepository.findByDni(dni)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));
        validateClienteAccess(cliente.getIdUsuario());
        return clienteMapper.toResponse(cliente);
    }

    public ClienteResponse findMine() {
        if (currentUserService.getCurrentRole() != RolUsuario.CLIENTE) {
            throw new ForbiddenException("Solo un cliente autenticado puede consultar este endpoint");
        }
        return clienteMapper.toResponse(getCliente(currentUserService.getCurrentUserId()));
    }

    @Transactional
    public ClienteResponse create(ClienteRequest request) {
        validateDniForCreate(request.getDni());
        String password = StringUtils.hasText(request.getContrasenia())
                ? request.getContrasenia()
                : UUID.randomUUID().toString();

        Usuario usuario = accountServiceSupport.createUsuario(
                request.getCorreo(),
                password,
                RolUsuario.CLIENTE,
                request.getHabilitado()
        );

        Cliente cliente = new Cliente();
        cliente.setUsuario(usuario);
        cliente.setNombres(request.getNombres().trim());
        cliente.setApellidos(request.getApellidos().trim());
        cliente.setDni(StringUtils.hasText(request.getDni()) ? request.getDni().trim() : null);
        cliente.setTelefono(request.getTelefono().trim());
        cliente.setDireccion(request.getDireccion().trim());
        return clienteMapper.toResponse(clienteRepository.save(cliente));
    }

    @Transactional
    public ClienteResponse update(Long idUsuario, ClienteRequest request) {
        Cliente cliente = getCliente(idUsuario);
        validateClienteAccessForWrite(idUsuario);
        validateDniForUpdate(request.getDni(), idUsuario);

        accountServiceSupport.updateUsuario(
                cliente.getUsuario(),
                request.getCorreo(),
                request.getContrasenia(),
                request.getHabilitado()
        );
        cliente.setNombres(request.getNombres().trim());
        cliente.setApellidos(request.getApellidos().trim());
        cliente.setDni(StringUtils.hasText(request.getDni()) ? request.getDni().trim() : null);
        cliente.setTelefono(request.getTelefono().trim());
        cliente.setDireccion(request.getDireccion().trim());
        return clienteMapper.toResponse(clienteRepository.save(cliente));
    }

    public Cliente getCliente(Long idUsuario) {
        return clienteRepository.findById(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));
    }

    private void validateDniForCreate(String dni) {
        if (StringUtils.hasText(dni) && clienteRepository.existsByDni(dni.trim())) {
            throw new DuplicateResourceException("Ya existe un cliente con ese DNI");
        }
    }

    private void validateDniForUpdate(String dni, Long idUsuario) {
        if (StringUtils.hasText(dni) && clienteRepository.existsByDniAndIdUsuarioNot(dni.trim(), idUsuario)) {
            throw new DuplicateResourceException("Ya existe un cliente con ese DNI");
        }
    }

    private void validateClienteAccess(Long idUsuarioObjetivo) {
        if (currentUserService.getCurrentRole() == RolUsuario.CLIENTE
                && !currentUserService.isCurrentUser(idUsuarioObjetivo)) {
            throw new ForbiddenException("No puede acceder a datos de otro cliente");
        }
    }

    private void validateClienteAccessForWrite(Long idUsuarioObjetivo) {
        RolUsuario rol = currentUserService.getCurrentRole();
        if (rol == RolUsuario.CLIENTE && !currentUserService.isCurrentUser(idUsuarioObjetivo)) {
            throw new ForbiddenException("No puede modificar datos de otro cliente");
        }
    }

    private Specification<Cliente> buildSpec(String q, String dni, String telefono) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(dni)) {
                predicates.add(cb.like(cb.lower(root.get("dni")), "%" + dni.trim().toLowerCase() + "%"));
            }
            if (StringUtils.hasText(telefono)) {
                predicates.add(cb.like(cb.lower(root.get("telefono")), "%" + telefono.trim().toLowerCase() + "%"));
            }
            if (StringUtils.hasText(q)) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                Join<Cliente, Usuario> userJoin = root.join("usuario");
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("nombres")), pattern),
                        cb.like(cb.lower(root.get("apellidos")), pattern),
                        cb.like(cb.lower(root.get("dni")), pattern),
                        cb.like(cb.lower(root.get("telefono")), pattern),
                        cb.like(cb.lower(userJoin.get("correo")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
