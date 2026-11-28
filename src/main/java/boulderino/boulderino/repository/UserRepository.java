package boulderino.boulderino.repository;

import boulderino.boulderino.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for accessing and managing user accounts.
 *
 * <p>Provides standard CRUD operations and methods for finding users.</p>
 */
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
