package api_healthy_pet.DTOs.response;

import api_healthy_pet.Enums.EspecialidadVeterinario;
import api_healthy_pet.Enums.RolUsuario;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "idUsuario",
        "correo",
        "rol",
        "habilitado",
        "nombres",
        "apellidos",
        "telefono",
        "numeroLicencia",
        "especialidades",
        "permisos"
})
public class AuthMeResponse {

    private Long idUsuario;
    private String correo;
    private RolUsuario rol;
    private Boolean habilitado;
    private String nombres;
    private String apellidos;
    private String telefono;
    private String numeroLicencia;
    private Set<EspecialidadVeterinario> especialidades;
    private List<String> permisos;
}
