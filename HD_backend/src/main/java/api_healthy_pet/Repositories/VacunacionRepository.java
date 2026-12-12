package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.Vacunacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VacunacionRepository extends JpaRepository<Vacunacion, Long> {

    List<Vacunacion> findByMascota_IdMascotaOrderByFechaAplicacionDesc(Long idMascota);

    List<Vacunacion> findByVeterinario_IdUsuarioOrderByFechaAplicacionDesc(Long idUsuarioVeterinario);

    List<Vacunacion> findByRegistroMedico_IdRegistroMedico(Long idRegistroMedico);
}
