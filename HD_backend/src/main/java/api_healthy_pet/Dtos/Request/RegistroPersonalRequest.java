package api_healthy_pet.DTOs.request;

import api_healthy_pet.Enums.EspecialidadVeterinario;
import api_healthy_pet.Enums.RolUsuario;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
public class RegistroPersonalRequest {

    @JsonAlias({"email"})
    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo debe tener un formato valido")
    private String correo;

    @JsonAlias({"password"})
    @NotBlank(message = "La contrasenia es obligatoria")
    @Size(min = 6, max = 255, message = "La contrasenia debe tener al menos 6 caracteres")
    private String contrasenia;

    @JsonAlias({"role"})
    @NotNull(message = "El rol es obligatorio")
    private RolUsuario rol;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Los nombres no pueden superar 100 caracteres")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos no pueden superar 100 caracteres")
    private String apellidos;

    @Size(max = 30, message = "El telefono no puede superar 30 caracteres")
    private String telefono;

    @Size(max = 50, message = "El numero de licencia no puede superar 50 caracteres")
    private String numeroLicencia;

    private Set<EspecialidadVeterinario> especialidades;

    private Boolean habilitado;
}
