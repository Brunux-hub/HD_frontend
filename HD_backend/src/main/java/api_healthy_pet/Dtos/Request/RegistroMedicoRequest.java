package api_healthy_pet.DTOs.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegistroMedicoRequest {

    @NotNull(message = "El id de la cita es obligatorio")
    private Long idCita;

    private String motivoConsulta;

    private String sintomas;

    private String diagnostico;

    private String tratamiento;

    @NotNull(message = "El peso es obligatorio")
    @Positive(message = "El peso debe ser mayor a 0")
    private Double peso;

    @Positive(message = "La temperatura debe ser mayor a 0")
    private Double temperatura;

    @Positive(message = "La frecuencia cardiaca debe ser mayor a 0")
    private Integer frecuenciaCardiaca;

    @Positive(message = "La frecuencia respiratoria debe ser mayor a 0")
    private Integer frecuenciaRespiratoria;

    private String observaciones;
}
