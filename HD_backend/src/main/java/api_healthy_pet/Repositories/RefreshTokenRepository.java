package api_healthy_pet.Repositories;

import api_healthy_pet.Entities.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByUsuario_IdUsuarioAndRevocadoFalse(Long idUsuario);

    @Modifying
    @Query("update RefreshToken rt set rt.revocado = true where rt.usuario.idUsuario = :idUsuario and rt.revocado = false")
    void revokeAllActiveByUsuario(@Param("idUsuario") Long idUsuario);
}
