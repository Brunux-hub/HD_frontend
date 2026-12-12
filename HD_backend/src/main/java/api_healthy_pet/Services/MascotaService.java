package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.MascotaRequest;
import api_healthy_pet.DTOs.response.MascotaResponse;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.Entities.Cliente;
import api_healthy_pet.Entities.Mascota;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.MascotaMapper;
import api_healthy_pet.Repositories.MascotaRepository;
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

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MascotaService {

    private final MascotaRepository mascotaRepository;
    private final MascotaMapper mascotaMapper;
    private final ClienteService clienteService;
    private final CurrentUserService currentUserService;

    public List<MascotaResponse> findAll(String q, String especie, Long idCliente, Boolean activo) {
        return mascotaRepository.findAll(buildSpec(q, especie, idCliente, activo), Sort.by(Sort.Direction.ASC, "idMascota"))
                .stream()
                .map(mascotaMapper::toResponse)
                .toList();
    }

    public PageResponse<MascotaResponse> findPaged(
            String q,
            String especie,
            Long idCliente,
            Boolean activo,
            int page,
            int size
    ) {
        Page<MascotaResponse> result = mascotaRepository
                .findAll(buildSpec(q, especie, idCliente, activo), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.ASC, "idMascota")))
                .map(mascotaMapper::toResponse);
        return PageResponse.from(result);
    }

    public MascotaResponse findById(Long idMascota) {
        Mascota mascota = getMascota(idMascota);
        validateMascotaAccess(mascota);
        return mascotaMapper.toResponse(mascota);
    }

    @Transactional
    public MascotaResponse create(MascotaRequest request) {
        Cliente cliente = clienteService.getCliente(request.getIdUsuarioCliente());
        Mascota mascota = new Mascota();
        applyRequest(mascota, request, cliente);
        return mascotaMapper.toResponse(mascotaRepository.save(mascota));
    }

    @Transactional
    public MascotaResponse update(Long idMascota, MascotaRequest request) {
        Mascota mascota = getMascota(idMascota);
        Cliente cliente = clienteService.getCliente(request.getIdUsuarioCliente());
        applyRequest(mascota, request, cliente);
        return mascotaMapper.toResponse(mascotaRepository.save(mascota));
    }

    @Transactional
    public void activate(Long idMascota) {
        Mascota mascota = getMascota(idMascota);
        mascota.setActivo(Boolean.TRUE);
        mascotaRepository.save(mascota);
    }

    @Transactional
    public void deactivate(Long idMascota) {
        Mascota mascota = getMascota(idMascota);
        mascota.setActivo(Boolean.FALSE);
        mascotaRepository.save(mascota);
    }

    public List<MascotaResponse> findByCliente(Long idUsuarioCliente) {
        validateClienteReadAccess(idUsuarioCliente);
        clienteService.getCliente(idUsuarioCliente);
        return mascotaRepository.findByCliente_IdUsuarioAndActivoTrue(idUsuarioCliente).stream()
                .map(mascotaMapper::toResponse)
                .toList();
    }

    public List<MascotaResponse> findMine() {
        if (currentUserService.getCurrentRole() != RolUsuario.CLIENTE) {
            throw new ForbiddenException("Solo un cliente puede consultar sus mascotas");
        }
        return findByCliente(currentUserService.getCurrentUserId());
    }

    public Mascota getMascota(Long idMascota) {
        return mascotaRepository.findById(idMascota)
                .orElseThrow(() -> new ResourceNotFoundException("Mascota no encontrada"));
    }

    private void applyRequest(Mascota mascota, MascotaRequest request, Cliente cliente) {
        mascota.setNombre(request.getNombre().trim());
        mascota.setEspecie(request.getEspecie().trim());
        mascota.setRaza(request.getRaza());
        mascota.setSexo(request.getSexo());
        mascota.setFechaNacimiento(request.getFechaNacimiento());
        mascota.setCliente(cliente);
        if (request.getActivo() != null) {
            mascota.setActivo(request.getActivo());
        } else if (mascota.getIdMascota() == null) {
            mascota.setActivo(Boolean.TRUE);
        }
    }

    private void validateMascotaAccess(Mascota mascota) {
        if (currentUserService.getCurrentRole() == RolUsuario.CLIENTE
                && !currentUserService.isCurrentUser(mascota.getCliente().getIdUsuario())) {
            throw new ForbiddenException("No puede acceder a mascotas de otro cliente");
        }
    }

    private void validateClienteReadAccess(Long idUsuarioCliente) {
        if (currentUserService.getCurrentRole() == RolUsuario.CLIENTE
                && !currentUserService.isCurrentUser(idUsuarioCliente)) {
            throw new ForbiddenException("No puede acceder a mascotas de otro cliente");
        }
    }

    private Specification<Mascota> buildSpec(String q, String especie, Long idCliente, Boolean activo) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(especie)) {
                predicates.add(cb.equal(cb.lower(root.get("especie")), especie.trim().toLowerCase()));
            }
            if (idCliente != null) {
                predicates.add(cb.equal(root.get("cliente").get("idUsuario"), idCliente));
            }
            if (activo != null) {
                predicates.add(cb.equal(root.get("activo"), activo));
            }
            if (StringUtils.hasText(q)) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                Join<Mascota, Cliente> clienteJoin = root.join("cliente");
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("nombre")), pattern),
                        cb.like(cb.lower(root.get("especie")), pattern),
                        cb.like(cb.lower(root.get("raza")), pattern),
                        cb.like(cb.lower(clienteJoin.get("nombres")), pattern),
                        cb.like(cb.lower(clienteJoin.get("apellidos")), pattern),
                        cb.like(cb.lower(clienteJoin.get("dni")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
