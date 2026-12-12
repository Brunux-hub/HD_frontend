package api_healthy_pet.DTOs.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class VeterinarioDashboardResponse {

    private Long idUsuarioVeterinario;
    private String veterinarioNombre;
    private LocalDate fecha;
    private long totalCitasHoy;
    private long pendientesOConfirmadasHoy;
    private long enEsperaHoy;
    private long enCursoHoy;
    private long finalizadasHoy;
    private long totalProximas;
    private List<CitaResponse> agendaDelDia;
    private List<CitaResponse> proximasCitas;
}
