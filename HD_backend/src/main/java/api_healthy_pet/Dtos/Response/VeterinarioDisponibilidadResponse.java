package api_healthy_pet.DTOs.response;

import api_healthy_pet.Enums.EspecialidadVeterinario;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
public class VeterinarioDisponibilidadResponse {

    private Long idUsuario;
    private String nombres;
    private String apellidos;
    private String numeroLicencia;
    private Set<EspecialidadVeterinario> especialidades;
    private LocalDate fecha;
    private List<CitaResponse> citasOcupadas;
    private List<HorarioDisponibleResponse> bloquesDisponibles;
}
