package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {

    boolean existsByJti(String jti);

    void deleteByExpiraEnBefore(LocalDateTime fecha);
}
