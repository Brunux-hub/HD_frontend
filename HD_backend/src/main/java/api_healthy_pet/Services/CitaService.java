package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.CitaEstadoRequest;
import api_healthy_pet.DTOs.request.CitaReprogramarRequest;
import api_healthy_pet.DTOs.request.CitaRequest;
import api_healthy_pet.DTOs.response.CitaResponse;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.Entities.Cita;
import api_healthy_pet.Entities.Mascota;
import api_healthy_pet.Entities.Recepcionista;
import api_healthy_pet.Entities.Servicio;
import api_healthy_pet.Entities.Veterinario;
import api_healthy_pet.Enums.EstadoCita;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.BadRequestException;
import api_healthy_pet.Exceptions.ConflictException;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.CitaMapper;
import api_healthy_pet.Repositories.CitaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CitaService {

    private final CitaRepository citaRepository;
    private final CitaMapper citaMapper;
    private final RecepcionistaService recepcionistaService;
    private final ServicioService servicioService;
    private final MascotaService mascotaService;
    private final VeterinarioService veterinarioService;
    private final CurrentUserService currentUserService;

    public List<CitaResponse> findAll(
            EstadoCita estado,
            LocalDate fecha,
            LocalDate desde,
            LocalDate hasta,
            Long idVeterinario,
            Long idMascota,
            Long idCliente,
            String q
    ) {
        return citaRepository.findAll(
                        buildSpec(estado, fecha, desde, hasta, idVeterinario, idMascota, idCliente, q),
                        Sort.by(Sort.Direction.ASC, "fechaProgramada")
                )
                .stream()
                .map(citaMapper::toResponse)
                .toList();
    }

    public PageResponse<CitaResponse> findPaged(
            EstadoCita estado,
            LocalDate fecha,
            LocalDate desde,
            LocalDate hasta,
            Long idVeterinario,
            Long idMascota,
            Long idCliente,
            String q,
            int page,
            int size
    ) {
        Page<CitaResponse> result = citaRepository
                .findAll(
                        buildSpec(estado, fecha, desde, hasta, idVeterinario, idMascota, idCliente, q),
                        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.ASC, "fechaProgramada"))
                )
                .map(citaMapper::toResponse);
        return PageResponse.from(result);
    }

    public CitaResponse findById(Long idCita) {
        Cita cita = getCita(idCita);
        validateReadAccess(cita);
        return citaMapper.toResponse(cita);
    }

    @Transactional
    public CitaResponse create(CitaRequest request) {
        Cita cita = new Cita();
        applyRequest(cita, request, null);
        cita.setEstado(EstadoCita.PROGRAMADA);
        return citaMapper.toResponse(citaRepository.save(cita));
    }

    @Transactional
    public CitaResponse update(Long idCita, CitaRequest request) {
        Cita cita = getCita(idCita);
        validateUpdatableState(cita);
        applyRequest(cita, request, idCita);
        return citaMapper.toResponse(citaRepository.save(cita));
    }

    @Transactional
    public CitaResponse reprogramar(Long idCita, CitaReprogramarRequest request) {
        Cita cita = getCita(idCita);
        validateUpdatableState(cita);

        Veterinario veterinario = request.getIdUsuarioVeterinario() != null
                ? veterinarioService.getVeterinario(request.getIdUsuarioVeterinario())
                : cita.getVeterinario();

        if (!Boolean.TRUE.equals(veterinario.getUsuario().getHabilitado())) {
            throw new BadRequestException("No se puede reprogramar una cita con un veterinario inactivo");
        }

        int duration = request.getDuracionMinutos() != null
                ? request.getDuracionMinutos()
                : (cita.getDuracionMinutos() != null ? cita.getDuracionMinutos() : 30);

        validateFutureDate(request.getFechaProgramada());
        validateNoScheduleConflict(
                veterinario.getIdUsuario(),
                cita.getMascota().getIdMascota(),
                request.getFechaProgramada(),
                duration,
                idCita
        );

        cita.setVeterinario(veterinario);
        cita.setFechaProgramada(request.getFechaProgramada());
        cita.setDuracionMinutos(duration);
        if (request.getNotas() != null) {
            cita.setNotas(request.getNotas());
        }
        return citaMapper.toResponse(citaRepository.save(cita));
    }

    @Transactional
    public CitaResponse changeEstado(Long idCita, CitaEstadoRequest request) {
        Cita cita = getCita(idCita);
        EstadoCita nuevoEstado = request.getEstado();
        validateRolePermissionForTransition(cita, nuevoEstado);
        validateTransition(cita.getEstado(), nuevoEstado);

        cita.setEstado(nuevoEstado);
        if (nuevoEstado == EstadoCita.EN_ESPERA && cita.getFechaLlegada() == null) {
            cita.setFechaLlegada(LocalDateTime.now());
        }
        return citaMapper.toResponse(citaRepository.save(cita));
    }

    public List<CitaResponse> findMine(
            LocalDate fecha,
            LocalDate desde,
            LocalDate hasta,
            EstadoCita estado
    ) {
        RolUsuario rol = currentUserService.getCurrentRole();
        Long currentId = currentUserService.getCurrentUserId();
        if (rol == RolUsuario.VETERINARIO) {
            return findAll(estado, fecha, desde, hasta, currentId, null, null, null);
        }
        if (rol == RolUsuario.CLIENTE) {
            return findAll(estado, fecha, desde, hasta, null, null, currentId, null);
        }
        throw new ForbiddenException("Solo clientes y veterinarios pueden consultar sus citas");
    }

    public List<CitaResponse> findByVeterinario(
            Long idUsuarioVeterinario,
            LocalDate fecha,
            LocalDate desde,
            LocalDate hasta,
            EstadoCita estado
    ) {
        if (currentUserService.getCurrentRole() == RolUsuario.VETERINARIO
                && !currentUserService.isCurrentUser(idUsuarioVeterinario)) {
            throw new ForbiddenException("No puede consultar citas de otro veterinario");
        }
        veterinarioService.getVeterinario(idUsuarioVeterinario);
        return findAll(estado, fecha, desde, hasta, idUsuarioVeterinario, null, null, null);
    }

    public List<CitaResponse> findByCliente(Long idUsuarioCliente) {
        if (currentUserService.getCurrentRole() == RolUsuario.CLIENTE
                && !currentUserService.isCurrentUser(idUsuarioCliente)) {
            throw new ForbiddenException("No puede consultar citas de otro cliente");
        }
        return citaRepository.findByMascota_Cliente_IdUsuario(idUsuarioCliente).stream()
                .map(citaMapper::toResponse)
                .toList();
    }

    public Cita getCita(Long idCita) {
        return citaRepository.findById(idCita)
                .orElseThrow(() -> new ResourceNotFoundException("Cita no encontrada"));
    }

    private void applyRequest(Cita cita, CitaRequest request, Long excludeIdCita) {
        Long recepId = resolveRecepcionistaId(request.getIdUsuarioRecepcionista());
        Recepcionista recepcionista = recepcionistaService.getRecepcionista(recepId);
        Servicio servicio = servicioService.getServicio(request.getIdServicio());
        Mascota mascota = mascotaService.getMascota(request.getIdMascota());
        Veterinario veterinario = veterinarioService.getVeterinario(request.getIdUsuarioVeterinario());

        if (!Boolean.TRUE.equals(recepcionista.getUsuario().getHabilitado())) {
            throw new BadRequestException("No se puede programar una cita con una recepcionista inactiva");
        }
        if (!Boolean.TRUE.equals(servicio.getActivo())) {
            throw new BadRequestException("No se puede programar una cita con un servicio inactivo");
        }
        if (!Boolean.TRUE.equals(mascota.getActivo())) {
            throw new BadRequestException("No se puede programar una cita para una mascota inactiva");
        }
        if (!Boolean.TRUE.equals(veterinario.getUsuario().getHabilitado())) {
            throw new BadRequestException("No se puede programar una cita con un veterinario inactivo");
        }

        int duration = request.getDuracionMinutos() != null ? request.getDuracionMinutos() : 30;
        validateFutureDate(request.getFechaProgramada());
        validateNoScheduleConflict(
                veterinario.getIdUsuario(),
                mascota.getIdMascota(),
                request.getFechaProgramada(),
                duration,
                excludeIdCita
        );

        cita.setMotivo(request.getMotivo().trim());
        cita.setNotas(request.getNotas());
        cita.setFechaProgramada(request.getFechaProgramada());
        cita.setDuracionMinutos(duration);
        cita.setRecepcionista(recepcionista);
        cita.setServicio(servicio);
        cita.setMascota(mascota);
        cita.setVeterinario(veterinario);
    }

    private Long resolveRecepcionistaId(Long requestedId) {
        RolUsuario rol = currentUserService.getCurrentRole();
        if (rol == RolUsuario.RECEPCIONISTA) {
            return requestedId != null ? requestedId : currentUserService.getCurrentUserId();
        }
        if (requestedId == null) {
            throw new BadRequestException("El id de recepcionista es obligatorio");
        }
        return requestedId;
    }

    private void validateFutureDate(LocalDateTime fechaProgramada) {
        if (fechaProgramada.isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw new BadRequestException("La fecha programada debe ser actual o futura");
        }
    }

    private void validateNoScheduleConflict(
            Long idVeterinario,
            Long idMascota,
            LocalDateTime start,
            int durationMinutes,
            Long excludeCitaId
    ) {
        LocalDateTime end = start.plusMinutes(durationMinutes);
        LocalDate date = start.toLocalDate();
        LocalDateTime dayStart = date.minusDays(1).atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atTime(23, 59, 59);

        List<Cita> vetCitas = citaRepository.findByVeterinario_IdUsuarioAndEstadoNotAndFechaProgramadaBetween(
                idVeterinario, EstadoCita.CANCELADA, dayStart, dayEnd
        );

        for (Cita existing : vetCitas) {
            if (excludeCitaId != null && existing.getIdCita().equals(excludeCitaId)) {
                continue;
            }
            if (overlaps(start, end, existing)) {
                throw new ConflictException("El veterinario ya tiene una cita programada en ese horario");
            }
        }

        List<Cita> petCitas = citaRepository.findByMascota_IdMascotaAndEstadoNotAndFechaProgramadaBetween(
                idMascota, EstadoCita.CANCELADA, dayStart, dayEnd
        );

        for (Cita existing : petCitas) {
            if (excludeCitaId != null && existing.getIdCita().equals(excludeCitaId)) {
                continue;
            }
            if (overlaps(start, end, existing)) {
                throw new ConflictException("La mascota ya tiene una cita programada en ese horario");
            }
        }
    }

    private boolean overlaps(LocalDateTime startA, LocalDateTime endA, Cita existing) {
        LocalDateTime startB = existing.getFechaProgramada();
        int durB = existing.getDuracionMinutos() != null ? existing.getDuracionMinutos() : 30;
        LocalDateTime endB = startB.plusMinutes(durB);
        return startA.isBefore(endB) && startB.isBefore(endA);
    }

    private void validateReadAccess(Cita cita) {
        RolUsuario rol = currentUserService.getCurrentRole();
        Long currentId = currentUserService.getCurrentUserId();

        if (rol == RolUsuario.ADMIN || rol == RolUsuario.RECEPCIONISTA) {
            return;
        }
        if (rol == RolUsuario.VETERINARIO && cita.getVeterinario().getIdUsuario().equals(currentId)) {
            return;
        }
        if (rol == RolUsuario.CLIENTE && cita.getMascota().getCliente().getIdUsuario().equals(currentId)) {
            return;
        }

        throw new ForbiddenException("No tiene permisos para acceder a esta cita");
    }

    private void validateUpdatableState(Cita cita) {
        if (cita.getEstado() != EstadoCita.PROGRAMADA && cita.getEstado() != EstadoCita.CONFIRMADA) {
            throw new BadRequestException("Solo se pueden modificar o reprogramar citas en estado PROGRAMADA o CONFIRMADA");
        }
    }

    private void validateRolePermissionForTransition(Cita cita, EstadoCita nuevoEstado) {
        RolUsuario rol = currentUserService.getCurrentRole();
        Long currentId = currentUserService.getCurrentUserId();

        if (rol == RolUsuario.ADMIN) {
            return;
        }
        if (rol == RolUsuario.RECEPCIONISTA) {
            if (nuevoEstado == EstadoCita.EN_CURSO || nuevoEstado == EstadoCita.FINALIZADA) {
                throw new ForbiddenException("La recepcionista no puede iniciar o finalizar la atencion clinica");
            }
            return;
        }
        if (rol == RolUsuario.VETERINARIO) {
            if (!cita.getVeterinario().getIdUsuario().equals(currentId)) {
                throw new ForbiddenException("No puede modificar citas asignadas a otro veterinario");
            }
            if (nuevoEstado != EstadoCita.EN_CURSO && nuevoEstado != EstadoCita.FINALIZADA) {
                throw new ForbiddenException("El veterinario solo puede pasar sus citas a EN_CURSO o FINALIZADA");
            }
            return;
        }

        throw new ForbiddenException("Rol no autorizado para cambiar el estado de la cita");
    }

    private void validateTransition(EstadoCita actual, EstadoCita nuevo) {
        if (actual == EstadoCita.FINALIZADA || actual == EstadoCita.CANCELADA) {
            throw new BadRequestException("La cita ya se encuentra en un estado terminal y no puede cambiar");
        }
        if (actual == nuevo) {
            throw new BadRequestException("La cita ya se encuentra en el estado solicitado");
        }

        boolean valid = switch (actual) {
            case PROGRAMADA -> nuevo == EstadoCita.CONFIRMADA
                    || nuevo == EstadoCita.EN_ESPERA
                    || nuevo == EstadoCita.EN_CURSO
                    || nuevo == EstadoCita.CANCELADA;
            case CONFIRMADA -> nuevo == EstadoCita.EN_ESPERA
                    || nuevo == EstadoCita.EN_CURSO
                    || nuevo == EstadoCita.CANCELADA;
            case EN_ESPERA -> nuevo == EstadoCita.EN_CURSO
                    || nuevo == EstadoCita.CANCELADA;
            case EN_CURSO -> nuevo == EstadoCita.FINALIZADA
                    || nuevo == EstadoCita.CANCELADA;
            default -> false;
        };

        if (!valid) {
            throw new BadRequestException("La transicion de estado de cita de " + actual + " a " + nuevo + " no es valida");
        }
    }

    private Specification<Cita> buildSpec(
            EstadoCita estado,
            LocalDate fecha,
            LocalDate desde,
            LocalDate hasta,
            Long idVeterinario,
            Long idMascota,
            Long idCliente,
            String q
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (estado != null) {
                predicates.add(cb.equal(root.get("estado"), estado));
            }
            if (fecha != null) {
                predicates.add(cb.between(
                        root.get("fechaProgramada"),
                        fecha.atStartOfDay(),
                        fecha.plusDays(1).atStartOfDay().minusNanos(1)
                ));
            } else {
                if (desde != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("fechaProgramada"), desde.atStartOfDay()));
                }
                if (hasta != null) {
                    predicates.add(cb.lessThanOrEqualTo(
                            root.get("fechaProgramada"),
                            hasta.plusDays(1).atStartOfDay().minusNanos(1)
                    ));
                }
            }
            if (idVeterinario != null) {
                predicates.add(cb.equal(root.get("veterinario").get("idUsuario"), idVeterinario));
            }
            if (idMascota != null) {
                predicates.add(cb.equal(root.get("mascota").get("idMascota"), idMascota));
            }
            if (idCliente != null) {
                predicates.add(cb.equal(root.get("mascota").get("cliente").get("idUsuario"), idCliente));
            }
            if (StringUtils.hasText(q)) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("motivo")), pattern),
                        cb.like(cb.lower(root.get("mascota").get("nombre")), pattern),
                        cb.like(cb.lower(root.get("mascota").get("cliente").get("nombres")), pattern),
                        cb.like(cb.lower(root.get("mascota").get("cliente").get("apellidos")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
