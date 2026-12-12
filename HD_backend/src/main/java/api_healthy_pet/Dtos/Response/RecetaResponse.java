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
        "idReceta",
        "idRegistroMedico",
        "numeroReceta",
        "fechaEmision",
        "indicacionesGenerales",
        "items"
})
public class RecetaResponse {

    private Long idReceta;
    private Long idRegistroMedico;
    private String numeroReceta;
    private LocalDateTime fechaEmision;
    private String indicacionesGenerales;
    private List<ItemRecetaResponse> items;
}
