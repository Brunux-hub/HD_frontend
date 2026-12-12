package api_healthy_pet.DTOs.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class AdminDashboardResponse {

    private LocalDate fechaReferencia;
    private Map<String, Long> usuariosPorRol;
    private long usuariosActivos;
    private long usuariosInactivos;
    private long totalClientes;
    private long totalMascotas;
    private long mascotasActivas;
    private long serviciosActivos;
    private long vacunasActivas;
    private long totalRegistrosMedicos;
    private long totalVacunaciones;

    private long citasHoyTotal;
    private long citasSemanaTotal;
    private long citasMesTotal;
    private Map<String, Long> citasHoyPorEstado;
    private Map<String, Long> citasSemanaPorEstado;
    private Map<String, Long> citasMesPorEstado;

    private BigDecimal ingresosHoy;
    private BigDecimal ingresosSemana;
    private BigDecimal ingresosMes;
    private BigDecimal ingresosHistoricos;
    private BigDecimal ingresosProyectadosMes;
}
