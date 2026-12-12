package api_healthy_pet.DTOs.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RefreshTokenRequest {

    @JsonAlias({"refresh_token"})
    @NotBlank(message = "El refresh token es obligatorio")
    private String refreshToken;
}
