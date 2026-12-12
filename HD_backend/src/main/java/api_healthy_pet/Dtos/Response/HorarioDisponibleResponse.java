package api_healthy_pet.DTOs.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HorarioDisponibleResponse {

    private LocalDateTime horaInicio;
    private LocalDateTime horaFin;
    private boolean disponible;
}
