package api_healthy_pet.Services;

import api_healthy_pet.DTOs.request.CambiarContraseniaRequest;
import api_healthy_pet.DTOs.request.LoginRequest;
import api_healthy_pet.DTOs.request.LogoutRequest;
import api_healthy_pet.DTOs.request.RefreshTokenRequest;
import api_healthy_pet.DTOs.request.RegistroPersonalRequest;
import api_healthy_pet.DTOs.response.AuthMeResponse;
import api_healthy_pet.DTOs.response.AuthResponse;
import api_healthy_pet.Entities.Administrador;
import api_healthy_pet.Entities.Recepcionista;
import api_healthy_pet.Entities.RefreshToken;
import api_healthy_pet.Entities.RevokedToken;
import api_healthy_pet.Entities.Usuario;
import api_healthy_pet.Entities.Veterinario;
import api_healthy_pet.Enums.EspecialidadVeterinario;
import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.BadRequestException;
import api_healthy_pet.Exceptions.DuplicateResourceException;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Exceptions.ResourceNotFoundException;
import api_healthy_pet.Exceptions.UnauthorizedException;
import api_healthy_pet.Repositories.AdministradorRepository;
import api_healthy_pet.Repositories.RecepcionistaRepository;
import api_healthy_pet.Repositories.RefreshTokenRepository;
import api_healthy_pet.Repositories.RevokedTokenRepository;
import api_healthy_pet.Repositories.UsuarioRepository;
import api_healthy_pet.Repositories.VeterinarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final Set<RolUsuario> STAFF_ROLES = Set.of(
            RolUsuario.ADMIN,
            RolUsuario.RECEPCIONISTA,
            RolUsuario.VETERINARIO
    );

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final AdministradorRepository administradorRepository;
    private final RecepcionistaRepository recepcionistaRepository;
    private final VeterinarioRepository veterinarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final CurrentUserService currentUserService;
    private final CustomUserDetailsService customUserDetailsService;
    private final AccountServiceSupport accountServiceSupport;
    private final PasswordEncoder passwordEncoder;

    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = accountServiceSupport.normalizeEmail(request.getCorreo());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getContrasenia())
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        validateActiveStaffUser(usuario);

        return issueTokens(usuario, userDetails);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String rawToken = request.getRefreshToken().trim();
        String hash = sha256Hex(rawToken);

        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("Refresh token invalido"));

        if (Boolean.TRUE.equals(stored.getRevocado())
                || stored.getExpiraEn().isBefore(LocalDateTime.now())) {
            throw new UnauthorizedException("Refresh token expirado o revocado");
        }

        Usuario usuario = stored.getUsuario();
        validateActiveStaffUser(usuario);

        stored.setRevocado(Boolean.TRUE);
        refreshTokenRepository.save(stored);

        UserDetails userDetails = customUserDetailsService.loadUserByUsername(usuario.getCorreo());
        return issueTokens(usuario, userDetails);
    }

    @Transactional
    public void logout(HttpServletRequest httpRequest, LogoutRequest request) {
        Usuario usuario = currentUserService.getCurrentUsuario();

        String rawAccessToken = extractBearerToken(httpRequest);
        if (StringUtils.hasText(rawAccessToken)) {
            try {
                String jti = jwtService.extractJti(rawAccessToken);
                Date exp = jwtService.extractExpiration(rawAccessToken);
                if (StringUtils.hasText(jti) && !revokedTokenRepository.existsByJti(jti)) {
                    RevokedToken revoked = new RevokedToken();
                    revoked.setJti(jti);
                    revoked.setIdUsuario(usuario.getIdUsuario());
                    revoked.setExpiraEn(LocalDateTime.ofInstant(
                            exp != null ? exp.toInstant() : Instant.now().plusMillis(jwtService.getJwtExpiration()),
                            ZoneId.systemDefault()
                    ));
                    revoked.setRevocadoEn(LocalDateTime.now());
                    revokedTokenRepository.save(revoked);
                }
            } catch (Exception ignored) {
                // If token parsing fails, still revoke refresh tokens for the authenticated user.
            }
        }

        if (request != null && StringUtils.hasText(request.getRefreshToken())) {
            String hash = sha256Hex(request.getRefreshToken().trim());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
                if (rt.getUsuario().getIdUsuario().equals(usuario.getIdUsuario())) {
                    rt.setRevocado(Boolean.TRUE);
                    refreshTokenRepository.save(rt);
                }
            });
        }

        refreshTokenRepository.revokeAllActiveByUsuario(usuario.getIdUsuario());
        SecurityContextHolder.clearContext();
    }

    public AuthMeResponse getCurrentUser() {
        Usuario usuario = currentUserService.getCurrentUsuario();
        return buildAuthMeResponse(usuario);
    }

    @Transactional
    public void changeOwnPassword(CambiarContraseniaRequest request) {
        Usuario usuario = currentUserService.getCurrentUsuario();
        if (!StringUtils.hasText(request.getContraseniaActual())) {
            throw new BadRequestException("La contrasenia actual es obligatoria");
        }
        if (!passwordEncoder.matches(request.getContraseniaActual(), usuario.getContraseniaHash())) {
            throw new BadRequestException("La contrasenia actual es incorrecta");
        }
        if (passwordEncoder.matches(request.getNuevaContrasenia(), usuario.getContraseniaHash())) {
            throw new BadRequestException("La nueva contrasenia debe ser diferente a la actual");
        }

        usuario.setContraseniaHash(passwordEncoder.encode(request.getNuevaContrasenia()));
        usuarioRepository.save(usuario);
        refreshTokenRepository.revokeAllActiveByUsuario(usuario.getIdUsuario());
    }

    @Transactional
    public AuthMeResponse registerStaff(RegistroPersonalRequest request) {
        if (request.getRol() == null || !STAFF_ROLES.contains(request.getRol())) {
            throw new BadRequestException("Solo se permite registrar cuentas internas: ADMIN, RECEPCIONISTA o VETERINARIO");
        }

        if (request.getRol() == RolUsuario.VETERINARIO) {
            if (!StringUtils.hasText(request.getNumeroLicencia())) {
                throw new BadRequestException("El numero de licencia es obligatorio para veterinarios");
            }
            if (veterinarioRepository.existsByNumeroLicencia(request.getNumeroLicencia().trim())) {
                throw new DuplicateResourceException("Ya existe un veterinario con ese numero de licencia");
            }
            Set<EspecialidadVeterinario> especialidades = request.getEspecialidades();
            if (especialidades == null || especialidades.isEmpty() || especialidades.size() > 2) {
                throw new BadRequestException("El veterinario debe tener entre 1 y 2 especialidades");
            }
        }

        Usuario usuario = accountServiceSupport.createUsuario(
                request.getCorreo(),
                request.getContrasenia(),
                request.getRol(),
                request.getHabilitado()
        );

        switch (request.getRol()) {
            case ADMIN -> {
                Administrador admin = new Administrador();
                admin.setUsuario(usuario);
                admin.setNombres(request.getNombres().trim());
                admin.setApellidos(request.getApellidos().trim());
                administradorRepository.save(admin);
            }
            case RECEPCIONISTA -> {
                Recepcionista recep = new Recepcionista();
                recep.setUsuario(usuario);
                recep.setNombres(request.getNombres().trim());
                recep.setApellidos(request.getApellidos().trim());
                recep.setTelefono(request.getTelefono());
                recepcionistaRepository.save(recep);
            }
            case VETERINARIO -> {
                Veterinario vet = new Veterinario();
                vet.setUsuario(usuario);
                vet.setNombres(request.getNombres().trim());
                vet.setApellidos(request.getApellidos().trim());
                vet.setTelefono(request.getTelefono());
                vet.setNumeroLicencia(request.getNumeroLicencia().trim());
                vet.setEspecialidades(request.getEspecialidades());
                veterinarioRepository.save(vet);
            }
            default -> throw new BadRequestException("Rol no permitido para registro interno");
        }

        return buildAuthMeResponse(usuario);
    }

    public AuthMeResponse buildAuthMeResponse(Usuario usuario) {
        AuthMeResponse response = new AuthMeResponse();
        response.setIdUsuario(usuario.getIdUsuario());
        response.setCorreo(usuario.getCorreo());
        response.setRol(usuario.getRol());
        response.setHabilitado(usuario.getHabilitado());
        response.setPermisos(permissionsForRole(usuario.getRol()));

        if (usuario.getRol() == RolUsuario.ADMIN) {
            administradorRepository.findById(usuario.getIdUsuario()).ifPresent(admin -> {
                response.setNombres(admin.getNombres());
                response.setApellidos(admin.getApellidos());
            });
        } else if (usuario.getRol() == RolUsuario.RECEPCIONISTA) {
            recepcionistaRepository.findById(usuario.getIdUsuario()).ifPresent(recep -> {
                response.setNombres(recep.getNombres());
                response.setApellidos(recep.getApellidos());
                response.setTelefono(recep.getTelefono());
            });
        } else if (usuario.getRol() == RolUsuario.VETERINARIO) {
            veterinarioRepository.findById(usuario.getIdUsuario()).ifPresent(vet -> {
                response.setNombres(vet.getNombres());
                response.setApellidos(vet.getApellidos());
                response.setTelefono(vet.getTelefono());
                response.setNumeroLicencia(vet.getNumeroLicencia());
                response.setEspecialidades(vet.getEspecialidades());
            });
        }

        return response;
    }

    private AuthResponse issueTokens(Usuario usuario, UserDetails userDetails) {
        String accessToken = jwtService.generateToken(userDetails, usuario.getIdUsuario(), usuario.getRol().name());
        String rawRefreshToken = generateRandomRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setTokenHash(sha256Hex(rawRefreshToken));
        refreshToken.setUsuario(usuario);
        refreshToken.setExpiraEn(LocalDateTime.now().plusNanos(jwtService.getRefreshExpiration() * 1_000_000L));
        refreshToken.setRevocado(Boolean.FALSE);
        refreshToken.setCreadoEn(LocalDateTime.now());
        refreshTokenRepository.save(refreshToken);

        AuthResponse response = new AuthResponse();
        response.setToken(accessToken);
        response.setAccessToken(accessToken);
        response.setRefreshToken(rawRefreshToken);
        response.setTokenType("Bearer");
        response.setExpiresIn(jwtService.getJwtExpiration() / 1000);
        response.setUsuario(buildAuthMeResponse(usuario));
        return response;
    }

    private void validateActiveStaffUser(Usuario usuario) {
        if (!Boolean.TRUE.equals(usuario.getHabilitado())) {
            throw new ForbiddenException("La cuenta de usuario se encuentra inactiva");
        }
        if (!STAFF_ROLES.contains(usuario.getRol())) {
            throw new ForbiddenException("Acceso permitido unicamente para personal interno (ADMIN, RECEPCIONISTA, VETERINARIO)");
        }
    }

    private String generateRandomRefreshToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    private String extractBearerToken(HttpServletRequest request) {
        if (request != null) {
            String header = request.getHeader("Authorization");
            if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
                return header.substring(7).trim();
            }
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getCredentials() instanceof String token) {
            return token;
        }
        return null;
    }

    private List<String> permissionsForRole(RolUsuario rol) {
        return switch (rol) {
            case ADMIN -> List.of(
                    "DASHBOARD_ADMIN",
                    "USUARIOS_GESTION",
                    "PERSONAL_GESTION",
                    "CATALOGOS_GESTION",
                    "CLIENTES_LECTURA",
                    "CLIENTES_ESCRITURA",
                    "MASCOTAS_LECTURA",
                    "MASCOTAS_ESCRITURA",
                    "CITAS_LECTURA",
                    "CITAS_ESCRITURA",
                    "HISTORIAL_CLINICO_LECTURA",
                    "HISTORIAL_CLINICO_ESCRITURA"
            );
            case RECEPCIONISTA -> List.of(
                    "DASHBOARD_RECEPCIONISTA",
                    "CLIENTES_LECTURA",
                    "CLIENTES_ESCRITURA",
                    "MASCOTAS_LECTURA",
                    "MASCOTAS_ESCRITURA",
                    "CITAS_LECTURA",
                    "CITAS_ESCRITURA",
                    "DISPONIBILIDAD_LECTURA",
                    "CATALOGOS_LECTURA"
            );
            case VETERINARIO -> List.of(
                    "DASHBOARD_VETERINARIO",
                    "CITAS_PROPIAS_LECTURA",
                    "CITAS_PROPIAS_ATENCION",
                    "CLIENTES_LECTURA",
                    "MASCOTAS_LECTURA",
                    "HISTORIAL_CLINICO_LECTURA",
                    "HISTORIAL_CLINICO_ESCRITURA",
                    "RECETAS_ESCRITURA",
                    "VACUNACIONES_ESCRITURA",
                    "CATALOGOS_LECTURA"
            );
            case CLIENTE -> List.of();
        };
    }
}
