package api_healthy_pet.DTOs.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({"idVacuna", "nombre", "descripcion", "fabricante", "dosisRequeridas", "diasRefuerzo", "activo"})
public class VacunaResponse {

    private Long idVacuna;
    private String nombre;
    private String descripcion;
    private String fabricante;
    private Integer dosisRequeridas;
    private Integer diasRefuerzo;
    private Boolean activo;
}
