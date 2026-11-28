package boulderino.boulderino.controller;

import boulderino.boulderino.dto.BoulderCreateDTO;
import boulderino.boulderino.dto.BoulderResponseDTO;
import boulderino.boulderino.dto.BoulderUpdateDTO;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.UserRepository;
import boulderino.boulderino.service.BoulderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for managing boulders.
 *
 * <p>Provides endpoints for retrieving, creating, updating, and deleting
 * boulders belonging to the authenticated user. All endpoints require
 * JWT-based authentication.</p>
 */
@RestController
@RequestMapping("/boulders")
@SecurityRequirement(name = "bearerAuth")
public class BoulderController {

    private final BoulderService boulderService;
    private final UserRepository userRepository;

    public BoulderController(BoulderService boulderService, UserRepository userRepository) {
        this.boulderService = boulderService;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves all boulders belonging to the authenticated user.
     *
     * @param authentication the authentication information of the current user
     * @return a list of the user's boulders
     */
    @Operation(summary = "Show all boulders of the logged-in user")
    @GetMapping
    public List<BoulderResponseDTO> getAllBoulders(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return boulderService.getAllBouldersByUser(user);
    }

    /**
     * Retrieves a specific boulder by its ID.
     *
     * @param id the ID of the requested boulder
     * @param authentication the authentication information of the current user
     * @return the requested boulder
     */
    @Operation(summary = "Search for a specific boulder by its ID")
    @GetMapping("/{id}")
    public BoulderResponseDTO getBoulderById(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return boulderService.getBoulderById(id, user);
    }

    /**
     * Creates a new boulder for the authenticated user.
     *
     * @param request the validated data required to create the boulder
     * @param authentication the authentication information of the current user
     * @return the created boulder
     */
    @Operation(summary = "Create a new boulder")
    @PostMapping
    public Boulder createBoulder(@Valid @RequestBody BoulderCreateDTO request, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return boulderService.createBoulder(request, user);
    }

    /**
     * Updates an existing boulder belonging to the authenticated user.
     *
     * @param id the ID of the boulder to update
     * @param request the data containing the updated boulder information
     * @param authentication the authentication information of the current user
     * @return the updated boulder
     */
    @Operation(summary = "Update an existing boulder")
    @PutMapping("/{id}")
    public BoulderResponseDTO updateBoulder(
        @PathVariable Long id,
        @Valid @RequestBody BoulderUpdateDTO request,
        Authentication authentication
    ) {
        User user = getCurrentUser(authentication);

        return boulderService.updateBoulder(id, request, user);
    }

    /**
     * Deletes a boulder belonging to the authenticated user.
     *
     * @param id the ID of the boulder to delete
     * @param authentication the authentication information of the current user
     */
    @Operation(summary = "Delete a boulder")
    @DeleteMapping("/{id}")
    public void deleteBoulder(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);

        boulderService.deleteBoulder(id, user);
    }

    /**
     * Retrieves the currently authenticated user from the database.
     *
     * @param authentication the authentication information of the current user
     * @return the corresponding user entity
     */
    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName()).orElseThrow();
    }
}
