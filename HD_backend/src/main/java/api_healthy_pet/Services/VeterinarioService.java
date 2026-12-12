package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.VeterinarioRequest;
import api_healthy_pet.DTOs.response.CitaResponse;
import api_healthy_pet.DTOs.response.HorarioDisponibleResponse;
import api_healthy_pet.DTOs.response.VeterinarioDisponibilidadResponse;
import api_healthy_pet.DTOs.response.VeterinarioResponse;
import api_healthy_pet.Entities.Cita;
import api_healthy_pet.Entities.Usuario;
import api_healthy_pet.Entities.Veterinario;
import api_healthy_pet.Enums.EspecialidadVeterinario;
import api_healthy_pet.Enums.EstadoCita;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.BadRequestException;
import api_healthy_pet.Exceptions.DuplicateResourceException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.CitaMapper;
import api_healthy_pet.Mappers.VeterinarioMapper;
import api_healthy_pet.Repositories.CitaRepository;
import api_healthy_pet.Repositories.VeterinarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VeterinarioService {

    private final VeterinarioRepository veterinarioRepository;
    private final VeterinarioMapper veterinarioMapper;
    private final AccountServiceSupport accountServiceSupport;
    private final CitaRepository citaRepository;
    private final CitaMapper citaMapper;

    @Value("${app.clinic.open-hour:8}")
    private int clinicOpenHour;

    @Value("${app.clinic.close-hour:20}")
    private int clinicCloseHour;

    public List<VeterinarioResponse> findAll() {
        return veterinarioRepository.findAll().stream()
                .map(veterinarioMapper::toResponse)
                .toList();
    }

    public VeterinarioResponse findById(Long idUsuario) {
        return veterinarioMapper.toResponse(getVeterinario(idUsuario));
    }

    @Transactional
    public VeterinarioResponse create(VeterinarioRequest request) {
        validateEspecialidades(request.getEspecialidades());
        if (veterinarioRepository.existsByNumeroLicencia(request.getNumeroLicencia().trim())) {
            throw new DuplicateResourceException("Ya existe un veterinario con ese numero de licencia");
        }

        Usuario usuario = accountServiceSupport.createUsuario(
                request.getCorreo(),
                request.getContrasenia(),
                RolUsuario.VETERINARIO,
                request.getHabilitado()
        );

        Veterinario veterinario = new Veterinario();
        veterinario.setUsuario(usuario);
        veterinario.setNombres(request.getNombres().trim());
        veterinario.setApellidos(request.getApellidos().trim());
        veterinario.setTelefono(request.getTelefono());
        veterinario.setNumeroLicencia(request.getNumeroLicencia().trim());
        veterinario.setEspecialidades(request.getEspecialidades());
        return veterinarioMapper.toResponse(veterinarioRepository.save(veterinario));
    }

    @Transactional
    public VeterinarioResponse update(Long idUsuario, VeterinarioRequest request) {
        Veterinario veterinario = getVeterinario(idUsuario);
        validateEspecialidades(request.getEspecialidades());
        if (veterinarioRepository.existsByNumeroLicenciaAndIdUsuarioNot(request.getNumeroLicencia().trim(), idUsuario)) {
            throw new DuplicateResourceException("Ya existe un veterinario con ese numero de licencia");
        }

        accountServiceSupport.updateUsuario(
                veterinario.getUsuario(),
                request.getCorreo(),
                request.getContrasenia(),
                request.getHabilitado()
        );
        veterinario.setNombres(request.getNombres().trim());
        veterinario.setApellidos(request.getApellidos().trim());
        veterinario.setTelefono(request.getTelefono());
        veterinario.setNumeroLicencia(request.getNumeroLicencia().trim());
        veterinario.setEspecialidades(request.getEspecialidades());
        return veterinarioMapper.toResponse(veterinarioRepository.save(veterinario));
    }

    public VeterinarioDisponibilidadResponse getDisponibilidad(
            Long idVeterinario,
            LocalDate fecha,
            Integer duracionMinutos
    ) {
        Veterinario veterinario = getVeterinario(idVeterinario);
        LocalDate targetDate = fecha != null ? fecha : LocalDate.now();
        int duration = normalizeDuration(duracionMinutos);
        return buildDisponibilidad(veterinario, targetDate, duration);
    }

    public List<VeterinarioDisponibilidadResponse> findDisponibilidadTodos(
            LocalDate fecha,
            Integer duracionMinutos,
            EspecialidadVeterinario especialidad
    ) {
        LocalDate targetDate = fecha != null ? fecha : LocalDate.now();
        int duration = normalizeDuration(duracionMinutos);

        List<Veterinario> veterinarios = especialidad != null
                ? veterinarioRepository.findByUsuario_HabilitadoTrueAndEspecialidadesContaining(especialidad)
                : veterinarioRepository.findByUsuario_HabilitadoTrue();

        return veterinarios.stream()
                .map(vet -> buildDisponibilidad(vet, targetDate, duration))
                .toList();
    }

    private VeterinarioDisponibilidadResponse buildDisponibilidad(
            Veterinario vet,
            LocalDate fecha,
            int durationMinutes
    ) {
        LocalDateTime dayStart = fecha.atStartOfDay();
        LocalDateTime dayEnd = fecha.plusDays(1).atStartOfDay().minusNanos(1);

        List<Cita> ocupadas = citaRepository
                .findByVeterinario_IdUsuarioAndEstadoNotAndFechaProgramadaBetween(
                        vet.getIdUsuario(),
                        EstadoCita.CANCELADA,
                        dayStart,
                        dayEnd
                )
                .stream()
                .sorted(Comparator.comparing(Cita::getFechaProgramada))
                .toList();

        List<CitaResponse> citasOcupadas = ocupadas.stream()
                .map(citaMapper::toResponse)
                .toList();

        List<HorarioDisponibleResponse> bloques = new ArrayList<>();
        LocalDateTime cursor = fecha.atTime(clinicOpenHour, 0);
        LocalDateTime closeBoundary = fecha.atTime(clinicCloseHour, 0);

        while (!cursor.plusMinutes(durationMinutes).isAfter(closeBoundary)) {
            LocalDateTime slotStart = cursor;
            LocalDateTime slotEnd = cursor.plusMinutes(durationMinutes);

            boolean overlaps = ocupadas.stream().anyMatch(cita -> {
                LocalDateTime citaStart = cita.getFechaProgramada();
                int citaDur = cita.getDuracionMinutos() != null ? cita.getDuracionMinutos() : 30;
                LocalDateTime citaEnd = citaStart.plusMinutes(citaDur);
                return slotStart.isBefore(citaEnd) && citaStart.isBefore(slotEnd);
            });

            bloques.add(new HorarioDisponibleResponse(slotStart, slotEnd, !overlaps));
            cursor = cursor.plusMinutes(durationMinutes);
        }

        VeterinarioDisponibilidadResponse response = new VeterinarioDisponibilidadResponse();
        response.setIdUsuario(vet.getIdUsuario());
        response.setNombres(vet.getNombres());
        response.setApellidos(vet.getApellidos());
        response.setNumeroLicencia(vet.getNumeroLicencia());
        response.setEspecialidades(vet.getEspecialidades());
        response.setFecha(fecha);
        response.setCitasOcupadas(citasOcupadas);
        response.setBloquesDisponibles(bloques);
        return response;
    }

    private int normalizeDuration(Integer duracionMinutos) {
        if (duracionMinutos == null) {
            return 30;
        }
        if (duracionMinutos < 10 || duracionMinutos > 240) {
            throw new BadRequestException("La duracion debe estar entre 10 y 240 minutos");
        }
        return duracionMinutos;
    }

    private void validateEspecialidades(Set<?> especialidades) {
        if (especialidades == null || especialidades.isEmpty() || especialidades.size() > 2) {
            throw new BadRequestException("El veterinario debe tener entre 1 y 2 especialidades");
        }
    }

    public Veterinario getVeterinario(Long idUsuario) {
        return veterinarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Veterinario no encontrado"));
    }
}
