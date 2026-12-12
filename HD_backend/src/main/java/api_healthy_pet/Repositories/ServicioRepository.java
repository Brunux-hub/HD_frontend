package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ServicioRepository extends JpaRepository<Servicio, Long>, JpaSpecificationExecutor<Servicio> {

    List<Servicio> findByActivoTrue();

    long countByActivoTrue();
}
