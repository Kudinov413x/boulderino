package boulderino.boulderino.repository;

import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.User;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for accessing and managing boulders.
 *
 * <p>Provides standard CRUD operations and methods for retrieving
 * boulders associated with a specific user.</p>
 */
public interface BoulderRepository extends JpaRepository<Boulder, Long> {
    /**
     * Retrieves all boulders created by the specified user.
     *
     * @param user the user whose boulders should be retrieved
     * @return a list of boulders belonging to the specified user
     */
    List<Boulder> findByUser(User user);
}
