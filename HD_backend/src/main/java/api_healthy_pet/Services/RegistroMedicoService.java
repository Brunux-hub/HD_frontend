package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.RegistroMedicoRequest;
import api_healthy_pet.DTOs.response.HistorialClinicoMascotaResponse;
import api_healthy_pet.DTOs.response.ItemRecetaResponse;
import api_healthy_pet.DTOs.response.RecetaResponse;
import api_healthy_pet.DTOs.response.RegistroMedicoResponse;
import api_healthy_pet.DTOs.response.VacunacionResponse;
import api_healthy_pet.Entities.Cita;
import api_healthy_pet.Entities.Mascota;
import api_healthy_pet.Entities.Receta;
import api_healthy_pet.Entities.RegistroMedico;
import api_healthy_pet.Enums.EstadoCita;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.BadRequestException;
import api_healthy_pet.Exceptions.DuplicateResourceException;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.ClienteMapper;
import api_healthy_pet.Mappers.ItemRecetaMapper;
import api_healthy_pet.Mappers.MascotaMapper;
import api_healthy_pet.Mappers.RecetaMapper;
import api_healthy_pet.Mappers.RegistroMedicoMapper;
import api_healthy_pet.Mappers.VacunacionMapper;
import api_healthy_pet.Repositories.ItemRecetaRepository;
import api_healthy_pet.Repositories.RecetaRepository;
import api_healthy_pet.Repositories.RegistroMedicoRepository;
import api_healthy_pet.Repositories.VacunacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RegistroMedicoService {

    private final RegistroMedicoRepository registroMedicoRepository;
    private final RegistroMedicoMapper registroMedicoMapper;
    private final RecetaRepository recetaRepository;
    private final RecetaMapper recetaMapper;
    private final ItemRecetaRepository itemRecetaRepository;
    private final ItemRecetaMapper itemRecetaMapper;
    private final VacunacionRepository vacunacionRepository;
    private final VacunacionMapper vacunacionMapper;
    private final MascotaService mascotaService;
    private final MascotaMapper mascotaMapper;
    private final ClienteMapper clienteMapper;
    private final CitaService citaService;
    private final CurrentUserService currentUserService;

    public List<RegistroMedicoResponse> findAll() {
        return registroMedicoRepository.findAll().stream()
                .filter(this::canRead)
                .map(this::toEnrichedResponse)
                .toList();
    }

    public RegistroMedicoResponse findById(Long idRegistroMedico) {
        RegistroMedico registroMedico = getRegistroMedico(idRegistroMedico);
        validateReadAccess(registroMedico);
        return toEnrichedResponse(registroMedico);
    }

    public RegistroMedicoResponse findByCita(Long idCita) {
        RegistroMedico registroMedico = registroMedicoRepository.findByCita_IdCita(idCita)
                .orElseThrow(() -> new ResourceNotFoundException("Registro medico no encontrado para la cita"));
        validateReadAccess(registroMedico);
        return toEnrichedResponse(registroMedico);
    }

    public List<RegistroMedicoResponse> findByMascota(Long idMascota) {
        mascotaService.getMascota(idMascota);
        RolUsuario rol = currentUserService.getCurrentRole();
        if (rol != RolUsuario.ADMIN && rol != RolUsuario.VETERINARIO) {
            throw new ForbiddenException("No tiene permisos para consultar registros medicos de mascotas");
        }
        return registroMedicoRepository.findByCita_Mascota_IdMascotaOrderByFechaDesc(idMascota).stream()
                .map(this::toEnrichedResponse)
                .toList();
    }

    public HistorialClinicoMascotaResponse getHistorialClinicoMascota(Long idMascota) {
        RolUsuario rol = currentUserService.getCurrentRole();
        if (rol != RolUsuario.ADMIN && rol != RolUsuario.VETERINARIO) {
            throw new ForbiddenException("Solo administradores y veterinarios pueden consultar el historial clinico completo");
        }

        Mascota mascota = mascotaService.getMascota(idMascota);
        List<RegistroMedicoResponse> consultas = registroMedicoRepository
                .findByCita_Mascota_IdMascotaOrderByFechaDesc(idMascota)
                .stream()
                .map(this::toEnrichedResponse)
                .toList();

        List<VacunacionResponse> vacunaciones = vacunacionRepository
                .findByMascota_IdMascotaOrderByFechaAplicacionDesc(idMascota)
                .stream()
                .map(vacunacionMapper::toResponse)
                .toList();

        HistorialClinicoMascotaResponse response = new HistorialClinicoMascotaResponse();
        response.setMascota(mascotaMapper.toResponse(mascota));
        response.setPropietario(clienteMapper.toResponse(mascota.getCliente()));
        response.setUltimoPeso(consultas.isEmpty() ? null : consultas.get(0).getPeso());
        response.setTotalConsultas(consultas.size());
        response.setTotalVacunaciones(vacunaciones.size());
        response.setConsultas(consultas);
        response.setVacunaciones(vacunaciones);
        return response;
    }

    @Transactional
    public RegistroMedicoResponse create(RegistroMedicoRequest request) {
        if (registroMedicoRepository.existsByCita_IdCita(request.getIdCita())) {
            throw new DuplicateResourceException("La cita ya tiene un registro medico asociado");
        }

        Cita cita = citaService.getCita(request.getIdCita());
        validateWriteAccess(cita);

        RegistroMedico registroMedico = new RegistroMedico();
        registroMedico.setCita(cita);
        registroMedico.setFecha(LocalDateTime.now());
        applyClinicalFields(registroMedico, request);
        return toEnrichedResponse(registroMedicoRepository.save(registroMedico));
    }

    @Transactional
    public RegistroMedicoResponse update(Long idRegistroMedico, RegistroMedicoRequest request) {
        RegistroMedico registroMedico = getRegistroMedico(idRegistroMedico);
        validateWriteAccess(registroMedico.getCita());

        Cita targetCita = citaService.getCita(request.getIdCita());
        validateWriteAccess(targetCita);

        if (!registroMedico.getCita().getIdCita().equals(request.getIdCita())
                && registroMedicoRepository.existsByCita_IdCita(request.getIdCita())) {
            throw new DuplicateResourceException("La cita ya tiene un registro medico asociado");
        }

        registroMedico.setCita(targetCita);
        applyClinicalFields(registroMedico, request);
        return toEnrichedResponse(registroMedicoRepository.save(registroMedico));
    }

    public RegistroMedico getRegistroMedico(Long idRegistroMedico) {
        return registroMedicoRepository.findById(idRegistroMedico)
                .orElseThrow(() -> new ResourceNotFoundException("Registro medico no encontrado"));
    }

    public boolean canRead(RegistroMedico registroMedico) {
        RolUsuario rol = currentUserService.getCurrentRole();
        Long currentId = currentUserService.getCurrentUserId();
        Cita cita = registroMedico.getCita();

        if (rol == RolUsuario.ADMIN || rol == RolUsuario.VETERINARIO) {
            return true;
        }
        if (rol == RolUsuario.CLIENTE) {
            return cita.getMascota().getCliente().getIdUsuario().equals(currentId);
        }
        return false;
    }

    public void validateWriteAccess(RegistroMedico registroMedico) {
        validateWriteAccess(registroMedico.getCita());
    }

    private void validateReadAccess(RegistroMedico registroMedico) {
        if (!canRead(registroMedico)) {
            throw new ForbiddenException("No tiene permisos para acceder a este registro medico");
        }
    }

    private void validateWriteAccess(Cita cita) {
        RolUsuario rol = currentUserService.getCurrentRole();
        Long currentId = currentUserService.getCurrentUserId();

        if (cita.getEstado() == EstadoCita.CANCELADA) {
            throw new BadRequestException("No se puede registrar o editar atencion clinica sobre una cita cancelada");
        }
        if (rol == RolUsuario.ADMIN) {
            return;
        }
        if (rol == RolUsuario.VETERINARIO && cita.getVeterinario().getIdUsuario().equals(currentId)) {
            return;
        }

        throw new ForbiddenException("Solo el veterinario asignado a la cita o un administrador pueden modificar este registro clinico");
    }

    private void applyClinicalFields(RegistroMedico registroMedico, RegistroMedicoRequest request) {
        registroMedico.setMotivoConsulta(request.getMotivoConsulta());
        registroMedico.setSintomas(request.getSintomas());
        registroMedico.setDiagnostico(request.getDiagnostico());
        registroMedico.setTratamiento(request.getTratamiento());
        registroMedico.setPeso(request.getPeso());
        registroMedico.setTemperatura(request.getTemperatura());
        registroMedico.setFrecuenciaCardiaca(request.getFrecuenciaCardiaca());
        registroMedico.setFrecuenciaRespiratoria(request.getFrecuenciaRespiratoria());
        registroMedico.setObservaciones(request.getObservaciones());
    }

    private RegistroMedicoResponse toEnrichedResponse(RegistroMedico registroMedico) {
        RegistroMedicoResponse response = registroMedicoMapper.toResponse(registroMedico);
        List<Receta> recetas = recetaRepository.findByRegistroMedico_IdRegistroMedico(registroMedico.getIdRegistroMedico());
        List<RecetaResponse> recetaResponses = recetas.stream().map(receta -> {
            RecetaResponse rr = recetaMapper.toResponse(receta);
            List<ItemRecetaResponse> items = itemRecetaRepository.findByReceta_IdReceta(receta.getIdReceta()).stream()
                    .map(itemRecetaMapper::toResponse)
                    .toList();
            rr.setItems(items);
            return rr;
        }).toList();
        response.setRecetas(recetaResponses);
        return response;
    }
}
