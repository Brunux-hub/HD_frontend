package api_healthy_pet.DTOs.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "idVacunacion",
        "idMascota",
        "mascotaNombre",
        "idVacuna",
        "vacunaNombre",
        "idUsuarioVeterinario",
        "veterinarioNombre",
        "idRegistroMedico",
        "fechaAplicacion",
        "proximaDosis",
        "lote",
        "observaciones"
})
public class VacunacionResponse {

    private Long idVacunacion;
    private Long idMascota;
    private String mascotaNombre;
    private Long idVacuna;
    private String vacunaNombre;
    private Long idUsuarioVeterinario;
    private String veterinarioNombre;
    private Long idRegistroMedico;
    private LocalDate fechaAplicacion;
    private LocalDate proximaDosis;
    private String lote;
    private String observaciones;
}
