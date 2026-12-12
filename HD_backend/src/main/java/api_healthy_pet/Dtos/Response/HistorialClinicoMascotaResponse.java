package api_healthy_pet.DTOs.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class HistorialClinicoMascotaResponse {

    private MascotaResponse mascota;
    private ClienteResponse propietario;
    private Double ultimoPeso;
    private int totalConsultas;
    private int totalVacunaciones;
    private List<RegistroMedicoResponse> consultas;
    private List<VacunacionResponse> vacunaciones;
}
