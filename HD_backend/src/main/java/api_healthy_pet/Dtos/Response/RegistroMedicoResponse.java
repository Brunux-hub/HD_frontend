package api_healthy_pet.DTOs.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "idRegistroMedico",
        "idCita",
        "fecha",
        "motivoConsulta",
        "sintomas",
        "diagnostico",
        "tratamiento",
        "peso",
        "temperatura",
        "frecuenciaCardiaca",
        "frecuenciaRespiratoria",
        "observaciones",
        "idUsuarioVeterinario",
        "veterinarioNombre",
        "servicioNombre",
        "mascota",
        "recetas"
})
public class RegistroMedicoResponse {

    private Long idRegistroMedico;
    private Long idCita;
    private LocalDateTime fecha;
    private String motivoConsulta;
    private String sintomas;
    private String diagnostico;
    private String tratamiento;
    private Double peso;
    private Double temperatura;
    private Integer frecuenciaCardiaca;
    private Integer frecuenciaRespiratoria;
    private String observaciones;
    private Long idUsuarioVeterinario;
    private String veterinarioNombre;
    private String servicioNombre;
    private MascotaResumenResponse mascota;
    private List<RecetaResponse> recetas;
}
