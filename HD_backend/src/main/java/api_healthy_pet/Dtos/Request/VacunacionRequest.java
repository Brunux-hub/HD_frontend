package api_healthy_pet.DTOs.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class VacunacionRequest {

    @NotNull(message = "El id de la mascota es obligatorio")
    private Long idMascota;

    @NotNull(message = "El id de la vacuna es obligatorio")
    private Long idVacuna;

    private Long idRegistroMedico;

    private LocalDate fechaAplicacion;

    private LocalDate proximaDosis;

    @Size(max = 60, message = "El lote no puede superar 60 caracteres")
    private String lote;

    private String observaciones;
}
