package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.Recepcionista;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RecepcionistaRepository extends JpaRepository<Recepcionista, Long>, JpaSpecificationExecutor<Recepcionista> {
}
