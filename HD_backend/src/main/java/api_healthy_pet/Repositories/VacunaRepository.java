package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.Vacuna;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface VacunaRepository extends JpaRepository<Vacuna, Long>, JpaSpecificationExecutor<Vacuna> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdVacunaNot(String nombre, Long idVacuna);

    List<Vacuna> findByActivoTrue();

    long countByActivoTrue();
}
