package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.Veterinario;
import api_healthy_pet.Enums.EspecialidadVeterinario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface VeterinarioRepository extends JpaRepository<Veterinario, Long>, JpaSpecificationExecutor<Veterinario> {

    boolean existsByNumeroLicencia(String numeroLicencia);

    boolean existsByNumeroLicenciaAndIdUsuarioNot(String numeroLicencia, Long idUsuario);

    List<Veterinario> findByUsuario_HabilitadoTrue();

    List<Veterinario> findByUsuario_HabilitadoTrueAndEspecialidadesContaining(EspecialidadVeterinario especialidad);
}
