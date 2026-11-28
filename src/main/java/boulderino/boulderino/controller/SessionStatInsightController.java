package boulderino.boulderino.controller;

import boulderino.boulderino.dto.SessionInsightsResponseDTO;
import boulderino.boulderino.entity.Session;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.SessionRepository;
import boulderino.boulderino.repository.UserRepository;
import boulderino.boulderino.service.SessionStatInsightService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for retrieving statistical insights about specific sessions.
 * These insight are used for the SessionStatsView in the Frontend.
 *
 * <p>Provides endpoints for accessing session-specific insights while ensuring
 * that users can only retrieve insights for their own sessions.
 *
 * <p>All endpoints require JWT-based authentication.
 */
@RestController
@RequestMapping("/sessions")
@SecurityRequirement(name = "bearerAuth")
public class SessionStatInsightController {

    private final SessionStatInsightService sessionStatInsightService;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;

    public SessionStatInsightController(
        SessionStatInsightService sessionStatInsightService,
        SessionRepository sessionRepository,
        UserRepository userRepository
    ) {
        this.sessionStatInsightService = sessionStatInsightService;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves statistical insights for a specific session.
     *
     * <p>Loads the requested session, verifies that it belongs to the authenticated user,
     * and delegates the generation of insights to the service.
     *
     * @param sessionId the ID of the session for which insights are requested
     * @param authentication authentication information of the current request
     * @return the statistical insights associated with the requested session
     * @throws org.springframework.web.server.ResponseStatusException if the session does not exist
     * @throws AccessDeniedException if the session does not belong to the authenticated user
     */
    @Operation(summary = "Get all insights for a specific session")
    @GetMapping("/{sessionId}/insights")
    public SessionInsightsResponseDTO getSessionInsights(@PathVariable Long sessionId, Authentication authentication) {
        User user = getCurrentUser(authentication);

        Session session = sessionRepository
            .findById(sessionId)
            .orElseThrow(() ->
                new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "Session nicht gefunden"
                )
            );

        if (!Objects.equals(session.getUser().getId(), user.getId())) {
            throw new AccessDeniedException("Du hast keinen Zugriff auf diese Session.");
        }

        return sessionStatInsightService.getSessionInsights(session, user);
    }

    /**
     * Retrieves the user associated with the current authentication.
     *
     * @param authentication authentication information of the current request
     * @return the authenticated user
     * @throws java.util.NoSuchElementException if no user exists for the authenticated email address
     */
    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName()).orElseThrow();
    }
}
