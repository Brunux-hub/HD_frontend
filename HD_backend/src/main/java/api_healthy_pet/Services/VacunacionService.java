package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.VacunacionRequest;
import api_healthy_pet.DTOs.response.VacunacionResponse;
import api_healthy_pet.Entities.Mascota;
import api_healthy_pet.Entities.RegistroMedico;
import api_healthy_pet.Entities.Vacuna;
import api_healthy_pet.Entities.Vacunacion;
import api_healthy_pet.Entities.Veterinario;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.BadRequestException;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.VacunacionMapper;
import api_healthy_pet.Repositories.VacunacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VacunacionService {

    private final VacunacionRepository vacunacionRepository;
    private final VacunacionMapper vacunacionMapper;
    private final MascotaService mascotaService;
    private final VacunaService vacunaService;
    private final VeterinarioService veterinarioService;
    private final RegistroMedicoService registroMedicoService;
    private final CurrentUserService currentUserService;

    public List<VacunacionResponse> findAll() {
        return vacunacionRepository.findAll().stream()
                .map(vacunacionMapper::toResponse)
                .toList();
    }

    public VacunacionResponse findById(Long idVacunacion) {
        return vacunacionMapper.toResponse(getVacunacion(idVacunacion));
    }

    public List<VacunacionResponse> findByMascota(Long idMascota) {
        mascotaService.getMascota(idMascota);
        return vacunacionRepository.findByMascota_IdMascotaOrderByFechaAplicacionDesc(idMascota).stream()
                .map(vacunacionMapper::toResponse)
                .toList();
    }

    @Transactional
    public VacunacionResponse create(VacunacionRequest request) {
        Mascota mascota = mascotaService.getMascota(request.getIdMascota());
        if (!Boolean.TRUE.equals(mascota.getActivo())) {
            throw new BadRequestException("No se puede vacunar a una mascota inactiva");
        }

        Vacuna vacuna = vacunaService.getVacuna(request.getIdVacuna());
        if (!Boolean.TRUE.equals(vacuna.getActivo())) {
            throw new BadRequestException("No se puede aplicar una vacuna inactiva");
        }

        RegistroMedico registroMedico = null;
        if (request.getIdRegistroMedico() != null) {
            registroMedico = registroMedicoService.getRegistroMedico(request.getIdRegistroMedico());
            if (!registroMedico.getCita().getMascota().getIdMascota().equals(mascota.getIdMascota())) {
                throw new BadRequestException("El registro medico no pertenece a la mascota indicada");
            }
            registroMedicoService.validateWriteAccess(registroMedico);
        }

        Veterinario veterinario = resolveApplyingVeterinarian(registroMedico);

        LocalDate fechaAplicacion = request.getFechaAplicacion() != null
                ? request.getFechaAplicacion()
                : LocalDate.now();

        LocalDate proximaDosis = request.getProximaDosis();
        if (proximaDosis == null && vacuna.getDiasRefuerzo() != null) {
            proximaDosis = fechaAplicacion.plusDays(vacuna.getDiasRefuerzo());
        }

        Vacunacion vacunacion = new Vacunacion();
        vacunacion.setMascota(mascota);
        vacunacion.setVacuna(vacuna);
        vacunacion.setVeterinario(veterinario);
        vacunacion.setRegistroMedico(registroMedico);
        vacunacion.setFechaAplicacion(fechaAplicacion);
        vacunacion.setProximaDosis(proximaDosis);
        vacunacion.setLote(request.getLote());
        vacunacion.setObservaciones(request.getObservaciones());
        return vacunacionMapper.toResponse(vacunacionRepository.save(vacunacion));
    }

    @Transactional
    public VacunacionResponse update(Long idVacunacion, VacunacionRequest request) {
        Vacunacion vacunacion = getVacunacion(idVacunacion);
        RolUsuario rol = currentUserService.getCurrentRole();
        Long currentId = currentUserService.getCurrentUserId();

        if (rol == RolUsuario.VETERINARIO && !vacunacion.getVeterinario().getIdUsuario().equals(currentId)) {
            throw new ForbiddenException("No puede modificar vacunaciones registradas por otro veterinario");
        }

        Mascota mascota = mascotaService.getMascota(request.getIdMascota());
        Vacuna vacuna = vacunaService.getVacuna(request.getIdVacuna());
        RegistroMedico registroMedico = null;
        if (request.getIdRegistroMedico() != null) {
            registroMedico = registroMedicoService.getRegistroMedico(request.getIdRegistroMedico());
            if (!registroMedico.getCita().getMascota().getIdMascota().equals(mascota.getIdMascota())) {
                throw new BadRequestException("El registro medico no pertenece a la mascota indicada");
            }
            registroMedicoService.validateWriteAccess(registroMedico);
        }

        LocalDate fechaAplicacion = request.getFechaAplicacion() != null
                ? request.getFechaAplicacion()
                : vacunacion.getFechaAplicacion();

        LocalDate proximaDosis = request.getProximaDosis();
        if (proximaDosis == null && vacuna.getDiasRefuerzo() != null) {
            proximaDosis = fechaAplicacion.plusDays(vacuna.getDiasRefuerzo());
        }

        vacunacion.setMascota(mascota);
        vacunacion.setVacuna(vacuna);
        vacunacion.setRegistroMedico(registroMedico);
        vacunacion.setFechaAplicacion(fechaAplicacion);
        vacunacion.setProximaDosis(proximaDosis);
        vacunacion.setLote(request.getLote());
        vacunacion.setObservaciones(request.getObservaciones());
        return vacunacionMapper.toResponse(vacunacionRepository.save(vacunacion));
    }

    public Vacunacion getVacunacion(Long idVacunacion) {
        return vacunacionRepository.findById(idVacunacion)
                .orElseThrow(() -> new ResourceNotFoundException("Vacunacion no encontrada"));
    }

    private Veterinario resolveApplyingVeterinarian(RegistroMedico registroMedico) {
        RolUsuario rol = currentUserService.getCurrentRole();
        if (rol == RolUsuario.VETERINARIO) {
            return veterinarioService.getVeterinario(currentUserService.getCurrentUserId());
        }
        if (registroMedico != null) {
            return registroMedico.getCita().getVeterinario();
        }
        return veterinarioService.findAll().stream()
                .findFirst()
                .map(v -> veterinarioService.getVeterinario(v.getIdUsuario()))
                .orElseThrow(() -> new BadRequestException("No existe ningun veterinario registrado"));
    }
}
