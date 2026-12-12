package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.Mascota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface MascotaRepository extends JpaRepository<Mascota, Long>, JpaSpecificationExecutor<Mascota> {

    List<Mascota> findByCliente_IdUsuario(Long idUsuarioCliente);

    List<Mascota> findByCliente_IdUsuarioAndActivoTrue(Long idUsuarioCliente);

    long countByActivo(Boolean activo);
}
