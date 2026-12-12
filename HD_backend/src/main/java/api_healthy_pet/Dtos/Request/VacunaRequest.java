package api_healthy_pet.DTOs.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class VacunaRequest {

    @NotBlank(message = "El nombre de la vacuna es obligatorio")
    @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
    private String nombre;

    private String descripcion;

    @Size(max = 100, message = "El fabricante no puede superar 100 caracteres")
    private String fabricante;

    @Positive(message = "Las dosis requeridas deben ser mayores a 0")
    private Integer dosisRequeridas;

    @Positive(message = "Los dias de refuerzo deben ser mayores a 0")
    private Integer diasRefuerzo;

    private Boolean activo;
}
