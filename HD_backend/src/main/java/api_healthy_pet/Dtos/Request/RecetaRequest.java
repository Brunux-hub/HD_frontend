package api_healthy_pet.DTOs.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class RecetaRequest {

    @NotNull(message = "El id del registro medico es obligatorio")
    private Long idRegistroMedico;

    private String indicacionesGenerales;

    @Valid
    private List<RecetaItemInlineRequest> items;
}
