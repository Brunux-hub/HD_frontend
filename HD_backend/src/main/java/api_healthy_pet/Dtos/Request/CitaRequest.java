package api_healthy_pet.DTOs.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CitaRequest {

    @NotBlank(message = "El motivo es obligatorio")
    private String motivo;

    private String notas;

    @NotNull(message = "La fecha programada es obligatoria")
    private LocalDateTime fechaProgramada;

    @Min(value = 10, message = "La duracion minima de la cita es 10 minutos")
    @Max(value = 240, message = "La duracion maxima de la cita es 240 minutos")
    private Integer duracionMinutos;

    private Long idUsuarioRecepcionista;

    @NotNull(message = "El id del servicio es obligatorio")
    private Long idServicio;

    @NotNull(message = "El id de la mascota es obligatorio")
    private Long idMascota;

    @NotNull(message = "El id del veterinario es obligatorio")
    private Long idUsuarioVeterinario;
}
