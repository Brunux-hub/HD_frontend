package api_healthy_pet.Services;

import api_healthy_pet.DTOs.response.AdminDashboardResponse;
import api_healthy_pet.DTOs.response.CitaResponse;
import api_healthy_pet.DTOs.response.RecepcionistaDashboardResponse;
import api_healthy_pet.DTOs.response.VeterinarioDashboardResponse;
import api_healthy_pet.Entities.Cita;
import api_healthy_pet.Entities.Veterinario;
import api_healthy_pet.Enums.EstadoCita;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.BadRequestException;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Mappers.CitaMapper;
import api_healthy_pet.Repositories.CitaRepository;
import api_healthy_pet.Repositories.ClienteRepository;
import api_healthy_pet.Repositories.MascotaRepository;
import api_healthy_pet.Repositories.RegistroMedicoRepository;
import api_healthy_pet.Repositories.ServicioRepository;
import api_healthy_pet.Repositories.UsuarioRepository;
import api_healthy_pet.Repositories.VacunaRepository;
import api_healthy_pet.Repositories.VacunacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private static final List<RolUsuario> STAFF_ROLES = List.of(
            RolUsuario.ADMIN,
            RolUsuario.RECEPCIONISTA,
            RolUsuario.VETERINARIO
    );

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final MascotaRepository mascotaRepository;
    private final ServicioRepository servicioRepository;
    private final VacunaRepository vacunaRepository;
    private final CitaRepository citaRepository;
    private final RegistroMedicoRepository registroMedicoRepository;
    private final VacunacionRepository vacunacionRepository;
    private final VeterinarioService veterinarioService;
    private final CurrentUserService currentUserService;
    private final CitaMapper citaMapper;

    public AdminDashboardResponse getAdminDashboard(LocalDate fecha) {
        LocalDate refDate = fecha != null ? fecha : LocalDate.now();
        LocalDateTime dayStart = refDate.atStartOfDay();
        LocalDateTime dayEnd = refDate.plusDays(1).atStartOfDay().minusNanos(1);

        LocalDate weekStartDate = refDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDateTime weekStart = weekStartDate.atStartOfDay();
        LocalDateTime weekEnd = weekStartDate.plusDays(7).atStartOfDay().minusNanos(1);

        LocalDateTime monthStart = refDate.withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = refDate.withDayOfMonth(refDate.lengthOfMonth()).plusDays(1).atStartOfDay().minusNanos(1);

        Map<String, Long> usuariosPorRol = new LinkedHashMap<>();
        for (RolUsuario rol : STAFF_ROLES) {
            usuariosPorRol.put(rol.name(), usuarioRepository.countByRol(rol));
        }

        AdminDashboardResponse response = new AdminDashboardResponse();
        response.setFechaReferencia(refDate);
        response.setUsuariosPorRol(usuariosPorRol);
        response.setUsuariosActivos(usuarioRepository.countByRolInAndHabilitado(STAFF_ROLES, Boolean.TRUE));
        response.setUsuariosInactivos(usuarioRepository.countByRolInAndHabilitado(STAFF_ROLES, Boolean.FALSE));
        response.setTotalClientes(clienteRepository.count());
        response.setTotalMascotas(mascotaRepository.count());
        response.setMascotasActivas(mascotaRepository.countByActivo(Boolean.TRUE));
        response.setServiciosActivos(servicioRepository.countByActivoTrue());
        response.setVacunasActivas(vacunaRepository.countByActivoTrue());
        response.setTotalRegistrosMedicos(registroMedicoRepository.count());
        response.setTotalVacunaciones(vacunacionRepository.count());

        response.setCitasHoyTotal(citaRepository.countByFechaProgramadaBetween(dayStart, dayEnd));
        response.setCitasSemanaTotal(citaRepository.countByFechaProgramadaBetween(weekStart, weekEnd));
        response.setCitasMesTotal(citaRepository.countByFechaProgramadaBetween(monthStart, monthEnd));

        response.setCitasHoyPorEstado(countCitasByEstado(dayStart, dayEnd));
        response.setCitasSemanaPorEstado(countCitasByEstado(weekStart, weekEnd));
        response.setCitasMesPorEstado(countCitasByEstado(monthStart, monthEnd));

        response.setIngresosHoy(nonNullMoney(citaRepository.sumPrecioByEstadoAndFechaBetween(EstadoCita.FINALIZADA, dayStart, dayEnd)));
        response.setIngresosSemana(nonNullMoney(citaRepository.sumPrecioByEstadoAndFechaBetween(EstadoCita.FINALIZADA, weekStart, weekEnd)));
        response.setIngresosMes(nonNullMoney(citaRepository.sumPrecioByEstadoAndFechaBetween(EstadoCita.FINALIZADA, monthStart, monthEnd)));
        response.setIngresosHistoricos(nonNullMoney(citaRepository.sumPrecioByEstado(EstadoCita.FINALIZADA)));
        response.setIngresosProyectadosMes(nonNullMoney(citaRepository.sumPrecioByEstadoNotAndFechaBetween(EstadoCita.CANCELADA, monthStart, monthEnd)));
        return response;
    }

    public RecepcionistaDashboardResponse getRecepcionistaDashboard(LocalDate fecha) {
        LocalDate targetDate = fecha != null ? fecha : LocalDate.now();
        LocalDateTime dayStart = targetDate.atStartOfDay();
        LocalDateTime dayEnd = targetDate.plusDays(1).atStartOfDay().minusNanos(1);

        List<Cita> citasDia = citaRepository.findByFechaProgramadaBetweenOrderByFechaProgramadaAsc(dayStart, dayEnd);

        RecepcionistaDashboardResponse response = new RecepcionistaDashboardResponse();
        response.setFecha(targetDate);
        response.setTotalCitasDia(citasDia.size());
        response.setPendientes(countInList(citasDia, EstadoCita.PROGRAMADA));
        response.setConfirmadas(countInList(citasDia, EstadoCita.CONFIRMADA));
        response.setEnEspera(countInList(citasDia, EstadoCita.EN_ESPERA));
        response.setEnCurso(countInList(citasDia, EstadoCita.EN_CURSO));
        response.setFinalizadas(countInList(citasDia, EstadoCita.FINALIZADA));
        response.setCanceladas(countInList(citasDia, EstadoCita.CANCELADA));

        response.setAgendaDelDia(citasDia.stream().map(citaMapper::toResponse).toList());
        response.setLlegadasEnEspera(citasDia.stream()
                .filter(c -> c.getEstado() == EstadoCita.EN_ESPERA)
                .sorted(Comparator.comparing(
                        c -> c.getFechaLlegada() != null ? c.getFechaLlegada() : c.getFechaProgramada()
                ))
                .map(citaMapper::toResponse)
                .toList());
        response.setCitasEnCurso(citasDia.stream()
                .filter(c -> c.getEstado() == EstadoCita.EN_CURSO)
                .map(citaMapper::toResponse)
                .toList());
        return response;
    }

    public VeterinarioDashboardResponse getVeterinarioDashboard(LocalDate fecha, Long idVeterinarioParam) {
        RolUsuario rol = currentUserService.getCurrentRole();
        Long currentId = currentUserService.getCurrentUserId();

        Long targetVetId;
        if (rol == RolUsuario.VETERINARIO) {
            if (idVeterinarioParam != null && !idVeterinarioParam.equals(currentId)) {
                throw new ForbiddenException("No puede acceder al dashboard clinico de otro veterinario");
            }
            targetVetId = currentId;
        } else {
            if (idVeterinarioParam == null) {
                throw new BadRequestException("Debe indicar el idVeterinario para consultar su dashboard");
            }
            targetVetId = idVeterinarioParam;
        }

        Veterinario veterinario = veterinarioService.getVeterinario(targetVetId);
        LocalDate targetDate = fecha != null ? fecha : LocalDate.now();
        LocalDateTime dayStart = targetDate.atStartOfDay();
        LocalDateTime dayEnd = targetDate.plusDays(1).atStartOfDay().minusNanos(1);

        List<Cita> agendaHoy = citaRepository
                .findByVeterinario_IdUsuarioAndFechaProgramadaBetweenOrderByFechaProgramadaAsc(
                        targetVetId, dayStart, dayEnd
                );

        LocalDateTime upcomingStart = dayEnd.plusNanos(1);
        LocalDateTime upcomingEnd = targetDate.plusDays(14).atTime(23, 59, 59);
        List<CitaResponse> proximas = citaRepository
                .findByVeterinario_IdUsuarioAndEstadoNotAndFechaProgramadaBetween(
                        targetVetId, EstadoCita.CANCELADA, upcomingStart, upcomingEnd
                )
                .stream()
                .sorted(Comparator.comparing(Cita::getFechaProgramada))
                .map(citaMapper::toResponse)
                .toList();

        VeterinarioDashboardResponse response = new VeterinarioDashboardResponse();
        response.setIdUsuarioVeterinario(veterinario.getIdUsuario());
        response.setVeterinarioNombre(veterinario.getNombres() + " " + veterinario.getApellidos());
        response.setFecha(targetDate);
        response.setTotalCitasHoy(agendaHoy.size());
        response.setPendientesOConfirmadasHoy(
                countInList(agendaHoy, EstadoCita.PROGRAMADA) + countInList(agendaHoy, EstadoCita.CONFIRMADA)
        );
        response.setEnEsperaHoy(countInList(agendaHoy, EstadoCita.EN_ESPERA));
        response.setEnCursoHoy(countInList(agendaHoy, EstadoCita.EN_CURSO));
        response.setFinalizadasHoy(countInList(agendaHoy, EstadoCita.FINALIZADA));
        response.setTotalProximas(proximas.size());
        response.setAgendaDelDia(agendaHoy.stream().map(citaMapper::toResponse).toList());
        response.setProximasCitas(proximas);
        return response;
    }

    private Map<String, Long> countCitasByEstado(LocalDateTime start, LocalDateTime end) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (EstadoCita estado : EstadoCita.values()) {
            counts.put(estado.name(), citaRepository.countByEstadoAndFechaProgramadaBetween(estado, start, end));
        }
        return counts;
    }

    private long countInList(List<Cita> citas, EstadoCita estado) {
        return citas.stream().filter(c -> c.getEstado() == estado).count();
    }

    private BigDecimal nonNullMoney(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
