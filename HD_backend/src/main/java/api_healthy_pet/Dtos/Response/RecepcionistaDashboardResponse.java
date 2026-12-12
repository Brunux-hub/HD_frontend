package api_healthy_pet.DTOs.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class RecepcionistaDashboardResponse {

    private LocalDate fecha;
    private long totalCitasDia;
    private long pendientes;
    private long confirmadas;
    private long enEspera;
    private long enCurso;
    private long finalizadas;
    private long canceladas;
    private List<CitaResponse> agendaDelDia;
    private List<CitaResponse> llegadasEnEspera;
    private List<CitaResponse> citasEnCurso;
}
