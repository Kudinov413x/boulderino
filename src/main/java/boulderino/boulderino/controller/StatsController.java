package boulderino.boulderino.controller;

import boulderino.boulderino.dto.DashboardStatDTO;
import boulderino.boulderino.dto.GradeDistributionResponseDTO;
import boulderino.boulderino.dto.SessionStatsDTO;
import boulderino.boulderino.dto.StatResponseDTO;
import boulderino.boulderino.dto.UntoppedGradeDistributionResponseDTO;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.UserRepository;
import boulderino.boulderino.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for retrieving statistical data about the authenticated user's climbing activity.
 *
 * <p>Provides endpoints for general statistics, session-specific statistics, dashboard metrics,
 * and grade distributions.
 *
 * <p>All endpoints require JWT-based authentication.
 */
@RestController
@RequestMapping("/stats")
@SecurityRequirement(name = "bearerAuth")
public class StatsController {

    private final StatsService statsService;
    private final UserRepository userRepository;

    public StatsController(StatsService statsService, UserRepository userRepository) {
        this.statsService = statsService;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves general climbing statistics for the authenticated user.
     *
     * @param authentication authentication information of the current request
     * @return the user's general statistics
     */
    @Operation(summary = "Get statistics of the logged-in user")
    @GetMapping
    public StatResponseDTO getStats(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return statsService.getStats(user);
    }

    /**
     * Retrieves statistical data for a specific session belonging to the authenticated user.
     *
     * @param authentication authentication information of the current request
     * @param sessionId the ID of the session
     * @return the statistics associated with the requested session
     */
    @Operation(summary = "Get statistics of specific Session of logged in User")
    @GetMapping("/session/{sessionId}")
    public SessionStatsDTO getSessionStats(Authentication authentication, @PathVariable Long sessionId) {
        User user = getCurrentUser(authentication);
        return statsService.getSessionStats(sessionId, user);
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

    /**
     * Retrieves dashboard statistics for the authenticated user.
     *
     * @param authentication authentication information of the current request
     * @return the user's dashboard statistics
     */
    @Operation(summary = "Get dashboard statistics of the logged-in user")
    @GetMapping("/dashboardStats")
    public DashboardStatDTO getDashboardStats(Authentication authentication) {
        User user = getCurrentUser(authentication);
        return statsService.getDashboardStats(user);
    }

    /**
     * Retrieves the grade distribution for a specific session belonging to the authenticated user.
     *
     * @param authentication authentication information of the current request
     * @param sessionId the ID of the session
     * @return the grade distribution for the requested session
     */
    @Operation(summary = "Get Grade Distribution of specific Session of logged in User")
    @GetMapping("/sessionGradeDistribution/{sessionId}")
    public GradeDistributionResponseDTO getSessionGradeDistribution(
        Authentication authentication,
        @PathVariable Long sessionId
    ) {
        User user = getCurrentUser(authentication);
        return statsService.getSessionGradeDistribution(sessionId, user);
    }

    /**
     * Retrieves the grade distribution and zone rate of untopped boulders in a specific session.
     *
     * @param authentication authentication information of the current request
     * @param sessionId the ID of the session
     * @return the grade distribution and zone rate of untopped boulders
     */
    @Operation(summary = "Get grade distribution and zone rate of untopped boulders in a specific session")
    @GetMapping("/sessionUntoppedGradeDistribution/{sessionId}")
    public UntoppedGradeDistributionResponseDTO getSessionUntoppedGradeDistribution(
        Authentication authentication,
        @PathVariable Long sessionId
    ) {
        User user = getCurrentUser(authentication);

        return statsService.getSessionUntoppedGradeDistribution(sessionId, user);
    }
}
