package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.Cita;
import api_healthy_pet.Enums.EstadoCita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long>, JpaSpecificationExecutor<Cita> {

    List<Cita> findByVeterinario_IdUsuario(Long idUsuarioVeterinario);

    List<Cita> findByVeterinario_IdUsuarioAndFechaProgramadaBetweenOrderByFechaProgramadaAsc(
            Long idUsuarioVeterinario,
            LocalDateTime inicio,
            LocalDateTime fin
    );

    List<Cita> findByMascota_Cliente_IdUsuario(Long idUsuarioCliente);

    List<Cita> findByEstado(EstadoCita estado);

    List<Cita> findByFechaProgramadaBetweenOrderByFechaProgramadaAsc(
            LocalDateTime inicio,
            LocalDateTime fin
    );

    List<Cita> findByVeterinario_IdUsuarioAndEstadoNotAndFechaProgramadaBetween(
            Long idUsuarioVeterinario,
            EstadoCita estadoExcluido,
            LocalDateTime inicio,
            LocalDateTime fin
    );

    List<Cita> findByMascota_IdMascotaAndEstadoNotAndFechaProgramadaBetween(
            Long idMascota,
            EstadoCita estadoExcluido,
            LocalDateTime inicio,
            LocalDateTime fin
    );

    long countByEstado(EstadoCita estado);

    long countByFechaProgramadaBetween(LocalDateTime inicio, LocalDateTime fin);

    long countByEstadoAndFechaProgramadaBetween(EstadoCita estado, LocalDateTime inicio, LocalDateTime fin);

    @Query("select coalesce(sum(c.servicio.precio), 0) from Cita c where c.estado = :estado")
    BigDecimal sumPrecioByEstado(@Param("estado") EstadoCita estado);

    @Query("select coalesce(sum(c.servicio.precio), 0) from Cita c where c.estado = :estado and c.fechaProgramada between :inicio and :fin")
    BigDecimal sumPrecioByEstadoAndFechaBetween(
            @Param("estado") EstadoCita estado,
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin
    );

    @Query("select coalesce(sum(c.servicio.precio), 0) from Cita c where c.estado <> :estadoExcluido and c.fechaProgramada between :inicio and :fin")
    BigDecimal sumPrecioByEstadoNotAndFechaBetween(
            @Param("estadoExcluido") EstadoCita estadoExcluido,
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin
    );
}
