package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.VacunaRequest;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.DTOs.response.VacunaResponse;
import api_healthy_pet.Entities.Vacuna;
import api_healthy_pet.Exceptions.DuplicateResourceException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.VacunaMapper;
import api_healthy_pet.Repositories.VacunaRepository;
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
public class VacunaService {

    private final VacunaRepository vacunaRepository;
    private final VacunaMapper vacunaMapper;

    public List<VacunaResponse> findAll(Boolean activo, String q) {
        return vacunaRepository.findAll(buildSpec(activo, q), Sort.by(Sort.Direction.ASC, "idVacuna"))
                .stream()
                .map(vacunaMapper::toResponse)
                .toList();
    }

    public PageResponse<VacunaResponse> findPaged(Boolean activo, String q, int page, int size) {
        Page<VacunaResponse> result = vacunaRepository
                .findAll(buildSpec(activo, q), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.ASC, "idVacuna")))
                .map(vacunaMapper::toResponse);
        return PageResponse.from(result);
    }

    public VacunaResponse findById(Long idVacuna) {
        return vacunaMapper.toResponse(getVacuna(idVacuna));
    }

    @Transactional
    public VacunaResponse create(VacunaRequest request) {
        String nombre = request.getNombre().trim();
        if (vacunaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new DuplicateResourceException("Ya existe una vacuna con ese nombre");
        }
        Vacuna vacuna = new Vacuna();
        applyRequest(vacuna, request, nombre);
        return vacunaMapper.toResponse(vacunaRepository.save(vacuna));
    }

    @Transactional
    public VacunaResponse update(Long idVacuna, VacunaRequest request) {
        Vacuna vacuna = getVacuna(idVacuna);
        String nombre = request.getNombre().trim();
        if (vacunaRepository.existsByNombreIgnoreCaseAndIdVacunaNot(nombre, idVacuna)) {
            throw new DuplicateResourceException("Ya existe una vacuna con ese nombre");
        }
        applyRequest(vacuna, request, nombre);
        return vacunaMapper.toResponse(vacunaRepository.save(vacuna));
    }

    @Transactional
    public void activate(Long idVacuna) {
        Vacuna vacuna = getVacuna(idVacuna);
        vacuna.setActivo(Boolean.TRUE);
        vacunaRepository.save(vacuna);
    }

    @Transactional
    public void deactivate(Long idVacuna) {
        Vacuna vacuna = getVacuna(idVacuna);
        vacuna.setActivo(Boolean.FALSE);
        vacunaRepository.save(vacuna);
    }

    public Vacuna getVacuna(Long idVacuna) {
        return vacunaRepository.findById(idVacuna)
                .orElseThrow(() -> new ResourceNotFoundException("Vacuna no encontrada"));
    }

    private void applyRequest(Vacuna vacuna, VacunaRequest request, String nombre) {
        vacuna.setNombre(nombre);
        vacuna.setDescripcion(request.getDescripcion());
        vacuna.setFabricante(request.getFabricante());
        vacuna.setDosisRequeridas(request.getDosisRequeridas() != null ? request.getDosisRequeridas() : 1);
        vacuna.setDiasRefuerzo(request.getDiasRefuerzo());
        if (request.getActivo() != null) {
            vacuna.setActivo(request.getActivo());
        } else if (vacuna.getIdVacuna() == null) {
            vacuna.setActivo(Boolean.TRUE);
        }
    }

    private Specification<Vacuna> buildSpec(Boolean activo, String q) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (activo != null) {
                predicates.add(cb.equal(root.get("activo"), activo));
            }
            if (StringUtils.hasText(q)) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("nombre")), pattern),
                        cb.like(cb.lower(root.get("fabricante")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
