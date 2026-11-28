package boulderino.boulderino.controller;

import boulderino.boulderino.dto.HighlightResponseDTO;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.UserRepository;
import boulderino.boulderino.service.HighlightsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for retrieving highlights of the authenticated user.
 *
 * <p>Provides personalized highlights based on the user's bouldering activity.
 * All endpoints require JWT-based authentication.
 */
@RestController
@RequestMapping("/highlights")
@SecurityRequirement(name = "bearerAuth")
public class HighlightsController {

    private final HighlightsService highlightsService;
    private final UserRepository userRepository;

    public HighlightsController(HighlightsService highlightsService, UserRepository userRepository) {
        this.highlightsService = highlightsService;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves the five most relevant highlights for the authenticated user.
     *
     * <p>The authenticated user's email address is used to look up the corresponding
     * user before requesting their highlights from the service.
     *
     * @param authentication the authentication information of the current request
     * @return a list of highlights for the authenticated user
     * @throws java.util.NoSuchElementException if no user exists for the authenticated email address
     */
    @Operation(summary = "Get the five most relevant highlights of the logged-in user")
    @GetMapping
    public List<HighlightResponseDTO> getHighlights(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName()).orElseThrow();

        return highlightsService.getHighlights(user);
    }
}
