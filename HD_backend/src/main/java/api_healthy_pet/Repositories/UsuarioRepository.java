package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.Usuario;
import api_healthy_pet.Enums.RolUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {

    Optional<Usuario> findByCorreo(String correo);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreo(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoAndIdUsuarioNot(String correo, Long idUsuario);

    boolean existsByCorreoIgnoreCaseAndIdUsuarioNot(String correo, Long idUsuario);

    List<Usuario> findByRolIn(Collection<RolUsuario> roles);

    long countByRol(RolUsuario rol);

    long countByRolAndHabilitado(RolUsuario rol, Boolean habilitado);

    long countByRolInAndHabilitado(Collection<RolUsuario> roles, Boolean habilitado);
}
