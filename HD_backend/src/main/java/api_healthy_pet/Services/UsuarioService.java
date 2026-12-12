package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.CambiarContraseniaRequest;
import api_healthy_pet.DTOs.request.RestablecerContraseniaRequest;
import api_healthy_pet.DTOs.request.UsuarioRequest;
import api_healthy_pet.DTOs.response.PageResponse;
import api_healthy_pet.DTOs.response.UsuarioResponse;
import api_healthy_pet.Entities.Usuario;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.BadRequestException;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Mappers.UsuarioMapper;
import api_healthy_pet.Repositories.AdministradorRepository;
import api_healthy_pet.Repositories.ClienteRepository;
import api_healthy_pet.Repositories.RecepcionistaRepository;
import api_healthy_pet.Repositories.RefreshTokenRepository;
import api_healthy_pet.Repositories.UsuarioRepository;
import api_healthy_pet.Repositories.VeterinarioRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final AdministradorRepository administradorRepository;
    private final RecepcionistaRepository recepcionistaRepository;
    private final VeterinarioRepository veterinarioRepository;
    private final ClienteRepository clienteRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UsuarioMapper usuarioMapper;
    private final AccountServiceSupport accountServiceSupport;
    private final CurrentUserService currentUserService;
    private final PasswordEncoder passwordEncoder;

    public List<UsuarioResponse> findAll(RolUsuario rol, Boolean habilitado, String q) {
        return usuarioRepository.findAll(buildSpec(rol, habilitado, q), Sort.by(Sort.Direction.ASC, "idUsuario"))
                .stream()
                .map(this::toEnrichedResponse)
                .toList();
    }

    public PageResponse<UsuarioResponse> findPaged(
            RolUsuario rol,
            Boolean habilitado,
            String q,
            int page,
            int size
    ) {
        Page<UsuarioResponse> result = usuarioRepository
                .findAll(buildSpec(rol, habilitado, q), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.ASC, "idUsuario")))
                .map(this::toEnrichedResponse);
        return PageResponse.from(result);
    }

    public UsuarioResponse findById(Long idUsuario) {
        return toEnrichedResponse(getUsuario(idUsuario));
    }

    @Transactional
    public UsuarioResponse update(Long idUsuario, UsuarioRequest request) {
        Usuario usuario = getUsuario(idUsuario);
        if (request.getRol() != usuario.getRol()) {
            throw new BadRequestException("No se permite cambiar el rol del usuario desde este endpoint");
        }
        Usuario updated = accountServiceSupport.updateUsuario(
                usuario,
                request.getCorreo(),
                request.getContrasenia(),
                request.getHabilitado()
        );
        if (Boolean.FALSE.equals(updated.getHabilitado())) {
            refreshTokenRepository.revokeAllActiveByUsuario(idUsuario);
        }
        return toEnrichedResponse(updated);
    }

    @Transactional
    public void activate(Long idUsuario) {
        Usuario usuario = getUsuario(idUsuario);
        usuario.setHabilitado(Boolean.TRUE);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void deactivate(Long idUsuario) {
        if (currentUserService.isCurrentUser(idUsuario)) {
            throw new BadRequestException("No puede desactivar su propia cuenta de usuario");
        }
        Usuario usuario = getUsuario(idUsuario);
        usuario.setHabilitado(Boolean.FALSE);
        usuarioRepository.save(usuario);
        refreshTokenRepository.revokeAllActiveByUsuario(idUsuario);
    }

    @Transactional
    public void changePassword(Long idUsuario, CambiarContraseniaRequest request) {
        Usuario usuario = getUsuario(idUsuario);

        boolean isAdmin = currentUserService.getCurrentRole() == RolUsuario.ADMIN;
        boolean isOwner = currentUserService.isCurrentUser(idUsuario);

        if (!isAdmin && !isOwner) {
            throw new ForbiddenException("No tiene permisos para cambiar la contrasenia de otro usuario");
        }

        if (isOwner) {
            if (!StringUtils.hasText(request.getContraseniaActual())) {
                throw new BadRequestException("La contrasenia actual es obligatoria");
            }
            if (!passwordEncoder.matches(request.getContraseniaActual(), usuario.getContraseniaHash())) {
                throw new BadRequestException("La contrasenia actual es incorrecta");
            }
        }

        usuario.setContraseniaHash(passwordEncoder.encode(request.getNuevaContrasenia()));
        usuarioRepository.save(usuario);
        refreshTokenRepository.revokeAllActiveByUsuario(idUsuario);
    }

    @Transactional
    public void resetPassword(Long idUsuario, RestablecerContraseniaRequest request) {
        Usuario usuario = getUsuario(idUsuario);
        usuario.setContraseniaHash(passwordEncoder.encode(request.getNuevaContrasenia()));
        usuarioRepository.save(usuario);
        refreshTokenRepository.revokeAllActiveByUsuario(idUsuario);
    }

    public Usuario getUsuario(Long idUsuario) {
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    private UsuarioResponse toEnrichedResponse(Usuario usuario) {
        UsuarioResponse response = usuarioMapper.toResponse(usuario);
        switch (usuario.getRol()) {
            case ADMIN -> administradorRepository.findById(usuario.getIdUsuario()).ifPresent(a -> {
                response.setNombres(a.getNombres());
                response.setApellidos(a.getApellidos());
            });
            case RECEPCIONISTA -> recepcionistaRepository.findById(usuario.getIdUsuario()).ifPresent(r -> {
                response.setNombres(r.getNombres());
                response.setApellidos(r.getApellidos());
                response.setTelefono(r.getTelefono());
            });
            case VETERINARIO -> veterinarioRepository.findById(usuario.getIdUsuario()).ifPresent(v -> {
                response.setNombres(v.getNombres());
                response.setApellidos(v.getApellidos());
                response.setTelefono(v.getTelefono());
            });
            case CLIENTE -> clienteRepository.findById(usuario.getIdUsuario()).ifPresent(c -> {
                response.setNombres(c.getNombres());
                response.setApellidos(c.getApellidos());
                response.setTelefono(c.getTelefono());
            });
        }
        return response;
    }

    private Specification<Usuario> buildSpec(RolUsuario rol, Boolean habilitado, String q) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (rol != null) {
                predicates.add(cb.equal(root.get("rol"), rol));
            }
            if (habilitado != null) {
                predicates.add(cb.equal(root.get("habilitado"), habilitado));
            }
            if (StringUtils.hasText(q)) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("correo")), pattern));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
