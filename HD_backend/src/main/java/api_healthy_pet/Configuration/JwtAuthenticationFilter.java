package api_healthy_pet.Configuration;

import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Repositories.RevokedTokenRepository;
import api_healthy_pet.Services.CustomUserDetailsService;
import api_healthy_pet.Services.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_STAFF_AUTHORITIES = Set.of(
            "ROLE_" + RolUsuario.ADMIN.name(),
            "ROLE_" + RolUsuario.RECEPCIONISTA.name(),
            "ROLE_" + RolUsuario.VETERINARIO.name()
    );

    private final JwtService jwtService;
    private final CustomUserDetailsService customUserDetailsService;
    private final RevokedTokenRepository revokedTokenRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = authHeader.substring(7).trim();
        if (!StringUtils.hasText(jwt)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String tokenType = jwtService.extractTokenType(jwt);
            String jti = jwtService.extractJti(jwt);
            String correo = jwtService.extractUsername(jwt);

            boolean isAccessToken = "ACCESS".equals(tokenType);
            boolean notRevoked = !StringUtils.hasText(jti) || !revokedTokenRepository.existsByJti(jti);

            if (isAccessToken
                    && notRevoked
                    && correo != null
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = customUserDetailsService.loadUserByUsername(correo);
                boolean hasAllowedStaffRole = userDetails.getAuthorities().stream()
                        .anyMatch(auth -> ALLOWED_STAFF_AUTHORITIES.contains(auth.getAuthority()));

                if (userDetails.isEnabled() && hasAllowedStaffRole && jwtService.isTokenValid(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authenticationToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    jwt,
                                    userDetails.getAuthorities()
                            );
                    authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                }
            }
        } catch (Exception ignored) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
