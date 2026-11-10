package sanctuary.backend.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sanctuary.backend.auth.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

    User findByUsername(String username);
    boolean existsByUsername(String username);
}
