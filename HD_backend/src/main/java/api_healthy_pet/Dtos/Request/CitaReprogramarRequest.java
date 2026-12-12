package api_healthy_pet.DTOs.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CitaReprogramarRequest {

    @NotNull(message = "La nueva fecha programada es obligatoria")
    private LocalDateTime fechaProgramada;

    private Long idUsuarioVeterinario;

    @Min(value = 10, message = "La duracion minima de la cita es 10 minutos")
    @Max(value = 240, message = "La duracion maxima de la cita es 240 minutos")
    private Integer duracionMinutos;

    private String notas;
}
