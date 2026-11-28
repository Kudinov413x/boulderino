package boulderino.boulderino.controller;

import boulderino.boulderino.dto.AttemptsCreateDTO;
import boulderino.boulderino.dto.AttemptsResponseDTO;
import boulderino.boulderino.entity.Attempts;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.UserRepository;
import boulderino.boulderino.service.AttemptsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for managing attempts.
 *
 * <p>Provides endpoints for retrieving, creating, updating, and deleting
 * attempts belonging to the authenticated user. All endpoints require
 * JWT-based authentication.</p>
 */
@RestController
@RequestMapping("/attempts")
@SecurityRequirement(name = "bearerAuth")
public class AttemptsController {

    private final AttemptsService attemptsService;
    private final UserRepository userRepository;

    public AttemptsController(AttemptsService attemptsService, UserRepository userRepository) {
        this.attemptsService = attemptsService;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves all attempts belonging to the authenticated user.
     *
     * @param authentication the authentication information of the current user
     * @return a list of the user's attempts
     */
    @Operation(summary = "Show all attempts of the logged-in user")
    @GetMapping
    public List<AttemptsResponseDTO> getAllAttempts(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return attemptsService.getAllAttemptsByUser(user);
    }

    /**
     * Retrieves a specific attempt by its ID.
     *
     * @param id the ID of the requested attempt
     * @param authentication the authentication information of the current user
     * @return the requested attempt
     */
    @Operation(summary = "Search for a specific attempt by its Id")
    @GetMapping("/{id}")
    public AttemptsResponseDTO getAttemptById(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return attemptsService.getAttemptById(id, user);
    }

    /**
     * Creates a new attempt for the authenticated user.
     *
     * @param request the validated data required to create the attempt
     * @param authentication the authentication information of the current user
     * @return the created attempt
     */
    @Operation(summary = "Create a new attempt")
    @PostMapping
    public Attempts createAttempt(@Valid @RequestBody AttemptsCreateDTO request, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return attemptsService.createAttempt(request, user);
    }

    /**
     * Updates an existing attempt belonging to the authenticated user.
     *
     * @param id the ID of the attempt to update
     * @param request the validated data containing the updated attempt information
     * @param authentication the authentication information of the current user
     * @return the updated attempt
     */
    @Operation(summary = "Update an existing attempt")
    @PutMapping("/{id}")
    public AttemptsResponseDTO updateAttempt(
        @PathVariable Long id,
        @Valid @RequestBody AttemptsResponseDTO request,
        Authentication authentication
    ) {
        User user = getCurrentUser(authentication);

        return attemptsService.updateAttempt(id, request, user);
    }

    /**
     * Deletes an attempt belonging to the authenticated user.
     *
     * @param id the ID of the attempt to delete
     * @param authentication the authentication information of the current user
     */
    @Operation(summary = "Delete an attempt")
    @DeleteMapping("/{id}")
    public void deleteAttempt(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);

        attemptsService.deleteAttempt(id, user);
    }

    /**
     * Retrieves the currently authenticated user from the database.
     *
     * @param authentication the authentication information of the current user
     * @return the corresponding user entity
     * @throws java.util.NoSuchElementException if no user with the authenticated email address exists
     */
    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName()).orElseThrow();
    }
}
