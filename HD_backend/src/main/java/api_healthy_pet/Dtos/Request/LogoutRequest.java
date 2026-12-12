package api_healthy_pet.DTOs.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class LogoutRequest {

    @JsonAlias({"refresh_token"})
    private String refreshToken;
}
