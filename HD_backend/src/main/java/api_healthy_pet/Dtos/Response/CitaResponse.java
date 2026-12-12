package api_healthy_pet.DTOs.response;

import api_healthy_pet.Enums.EstadoCita;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "idCita",
        "motivo",
        "notas",
        "estado",
        "fechaProgramada",
        "duracionMinutos",
        "fechaLlegada",
        "idUsuarioRecepcionista",
        "idServicio",
        "servicioNombre",
        "servicioPrecio",
        "idMascota",
        "mascotaNombre",
        "clienteNombre",
        "idUsuarioVeterinario",
        "veterinarioNombre"
})
public class CitaResponse {

    private Long idCita;
    private String motivo;
    private String notas;
    private EstadoCita estado;
    private LocalDateTime fechaProgramada;
    private Integer duracionMinutos;
    private LocalDateTime fechaLlegada;
    private Long idUsuarioRecepcionista;
    private Long idServicio;
    private String servicioNombre;
    private BigDecimal servicioPrecio;
    private Long idMascota;
    private String mascotaNombre;
    private String clienteNombre;
    private Long idUsuarioVeterinario;
    private String veterinarioNombre;
}
