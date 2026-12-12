package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.ServicioRequest;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.DTOs.response.ServicioResponse;
import api_healthy_pet.Entities.Servicio;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.ServicioMapper;
import api_healthy_pet.Repositories.ServicioRepository;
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
public class ServicioService {

    private final ServicioRepository servicioRepository;
    private final ServicioMapper servicioMapper;

    public List<ServicioResponse> findAll(Boolean activo, String q) {
        return servicioRepository.findAll(buildSpec(activo, q), Sort.by(Sort.Direction.ASC, "idServicio"))
                .stream()
                .map(servicioMapper::toResponse)
                .toList();
    }

    public PageResponse<ServicioResponse> findPaged(Boolean activo, String q, int page, int size) {
        Page<ServicioResponse> result = servicioRepository
                .findAll(buildSpec(activo, q), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.ASC, "idServicio")))
                .map(servicioMapper::toResponse);
        return PageResponse.from(result);
    }

    public ServicioResponse findById(Long idServicio) {
        return servicioMapper.toResponse(getServicio(idServicio));
    }

    @Transactional
    public ServicioResponse create(ServicioRequest request) {
        Servicio servicio = new Servicio();
        applyRequest(servicio, request);
        return servicioMapper.toResponse(servicioRepository.save(servicio));
    }

    @Transactional
    public ServicioResponse update(Long idServicio, ServicioRequest request) {
        Servicio servicio = getServicio(idServicio);
        applyRequest(servicio, request);
        return servicioMapper.toResponse(servicioRepository.save(servicio));
    }

    @Transactional
    public void activate(Long idServicio) {
        Servicio servicio = getServicio(idServicio);
        servicio.setActivo(Boolean.TRUE);
        servicioRepository.save(servicio);
    }

    @Transactional
    public void deactivate(Long idServicio) {
        Servicio servicio = getServicio(idServicio);
        servicio.setActivo(Boolean.FALSE);
        servicioRepository.save(servicio);
    }

    public Servicio getServicio(Long idServicio) {
        return servicioRepository.findById(idServicio)
                .orElseThrow(() -> new ResourceNotFoundException("Servicio no encontrado"));
    }

    private void applyRequest(Servicio servicio, ServicioRequest request) {
        servicio.setNombre(request.getNombre().trim());
        servicio.setDescripcion(request.getDescripcion());
        servicio.setPrecio(request.getPrecio());
        if (request.getActivo() != null) {
            servicio.setActivo(request.getActivo());
        } else if (servicio.getIdServicio() == null) {
            servicio.setActivo(Boolean.TRUE);
        }
    }

    private Specification<Servicio> buildSpec(Boolean activo, String q) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (activo != null) {
                predicates.add(cb.equal(root.get("activo"), activo));
            }
            if (StringUtils.hasText(q)) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("nombre")), pattern),
                        cb.like(cb.lower(root.get("descripcion")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
