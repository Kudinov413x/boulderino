package boulderino.boulderino.service;

import boulderino.boulderino.dto.RegisterRequestDTO;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Handles user registration and account management.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Creates the service with the dependencies required for user management.
     *
     * @param userRepository repository for user persistence and queries
     * @param passwordEncoder encoder used to securely hash user passwords
     */
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registers a new user after checking that the email address is not already in use.
     * The password is encoded before the user is saved.
     *
     * @param request the registration data containing the user's name, email, and password
     * @return the saved user entity
     * @throws IllegalArgumentException if the email address is already registered
     */
    public User registerUser(RegisterRequestDTO request) {
        // Prüfen, ob die E-Mail bereits verwendet wird
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("E-Mail wird bereits verwendet");
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());

        // password has to be always safed in the encoded format!
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        return userRepository.save(user);
    }

    /**
     * Deletes a user account by its ID.
     *
     * @param userId the ID of the user to delete
     * @throws IllegalArgumentException if no user with the specified ID exists
     */
    @Transactional
    public void deleteUser(Long userId) {
        User user = userRepository
            .findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User nicht gefunden"));

        userRepository.delete(user);
    }
}
