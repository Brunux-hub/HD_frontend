package api_healthy_pet.Configuration;

import api_healthy_pet.Enums.RolUsuario;
import api_healthy_pet.Exceptions.ForbiddenException;
import api_healthy_pet.Exceptions.UnauthorizedException;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Aspect
@Component
public class RoleAuthorizationAspect {

    @Before("@annotation(api_healthy_pet.Configuration.AuthorizeRoles) || @within(api_healthy_pet.Configuration.AuthorizeRoles)")
    public void authorize(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        AuthorizeRoles annotation = method.getAnnotation(AuthorizeRoles.class);
        if (annotation == null) {
            annotation = joinPoint.getTarget().getClass().getAnnotation(AuthorizeRoles.class);
        }
        if (annotation == null || annotation.value().length == 0) {
            return;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("Autenticacion requerida");
        }

        Set<String> allowedAuthorities = Arrays.stream(annotation.value())
                .map(RolUsuario::name)
                .map(role -> "ROLE_" + role)
                .collect(Collectors.toSet());

        boolean authorized = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(allowedAuthorities::contains);

        if (!authorized) {
            throw new ForbiddenException("No tiene permisos suficientes para realizar esta accion");
        }
    }
}
