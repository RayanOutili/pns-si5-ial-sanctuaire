package sanctuary.backend.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sanctuary.backend.auth.model.RefreshToken;
import sanctuary.backend.auth.model.User;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);
    Optional<RefreshToken> findByUser(User user);

}
