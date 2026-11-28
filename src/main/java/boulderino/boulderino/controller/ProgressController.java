package boulderino.boulderino.controller;

import boulderino.boulderino.dto.AttributeStatsResponseDTO;
import boulderino.boulderino.dto.FilteredProgressDTO;
import boulderino.boulderino.dto.GradeDistributionResponseDTO;
import boulderino.boulderino.dto.GradeStatsResponseDTO;
import boulderino.boulderino.dto.MaxGradeOverTimeDTO;
import boulderino.boulderino.dto.ProgressFilterCountResponseDTO;
import boulderino.boulderino.dto.ProgressOverTimeResponseDTO;
import boulderino.boulderino.dto.ProgressResponseDTO;
import boulderino.boulderino.dto.StrengthWeaknessResponseDTO;
import boulderino.boulderino.entity.BoulderAttribute;
import boulderino.boulderino.entity.ClimbingStyle;
import boulderino.boulderino.entity.Grade;
import boulderino.boulderino.entity.GripType;
import boulderino.boulderino.entity.RouteCharacter;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.entity.WallAngle;
import boulderino.boulderino.repository.UserRepository;
import boulderino.boulderino.service.ProgressOverTimeService;
import boulderino.boulderino.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for retrieving the authenticated user's climbing progress and statistics.
 *
 * <p>Provides endpoints for general progress metrics, grade statistics, personal bests,
 * attribute-based analysis, filtered statistics, and progress over time.
 *
 * <p>All endpoints require JWT-based authentication.
 */
@RestController
@RequestMapping("/progress")
@SecurityRequirement(name = "bearerAuth")
public class ProgressController {

    private final ProgressService progressService;
    private final ProgressOverTimeService progressOverTimeService;
    private final UserRepository userRepository;

    public ProgressController(
        ProgressService progressService,
        ProgressOverTimeService progressOverTimeService,
        UserRepository userRepository
    ) {
        this.progressService = progressService;
        this.progressOverTimeService = progressOverTimeService;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves an overview of the authenticated user's climbing progress.
     *
     * @param authentication authentication information of the current request
     * @return general climbing progress statistics
     */
    @Operation(summary = "Get general progress statistics of the authenticated user")
    @GetMapping
    public ProgressResponseDTO getProgress(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return progressService.getProgress(user);
    }

    /**
     * Retrieves climbing progress statistics grouped by grade.
     *
     * @param authentication authentication information of the current request
     * @return a list of statistics for each grade
     */
    @Operation(summary = "Get progress statistics for each grade")
    @GetMapping("/grades")
    public List<GradeStatsResponseDTO> getGradeStats(Authentication authentication) {
        User user = getCurrentUser(authentication);
        return progressService.getGradeStats(user);
    }

    /**
     * Retrieves a timeline of the authenticated user's personal best grades.
     *
     * @param authentication authentication information of the current request
     * @return a chronological list of personal best grade records
     */
    @Operation(summary = "Get a timeline of personal best grades")
    @GetMapping("/timeline/max-grade")
    public List<MaxGradeOverTimeDTO> getMaxGradeOverTime(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return progressService.getMaxGradeOverTime(user);
    }

    /**
     * Retrieves the highest grade achieved within a specified date range.
     *
     * @param startDate beginning of the date range
     * @param endDate end of the date range
     * @param authentication authentication information of the current request
     * @return the highest grade achieved during the specified period
     */
    @Operation(summary = "Get the highest grade achieved within a date range")
    @GetMapping("/withinTimeFrame/max-grade")
    public String getMaxGradeForPeriod(
        @RequestParam LocalDate startDate,
        @RequestParam LocalDate endDate,
        Authentication authentication
    ) {
        User user = getCurrentUser(authentication);

        return progressService.getMaxGradeForPeriod(user, startDate, endDate);
    }

    /**
     * Retrieves the distribution of grades among the user's completed boulders.
     *
     * @param authentication authentication information of the current request
     * @return the grade distribution statistics
     */
    @Operation(summary = "Get the grade distribution of the authenticated user")
    @GetMapping("/grade-distribution")
    public GradeDistributionResponseDTO getGradeDistribution(Authentication authentication) {
        User user = getCurrentUser(authentication);
        return progressService.getGradeDistribution(user);
    }

    /**
     * Retrieves progress statistics for a specific boulder attribute.
     *
     * @param authentication authentication information of the current request
     * @param attributeType the boulder attribute to analyze
     * @return progress statistics grouped by the selected attribute
     */
    @Operation(summary = "Get progress statistics for a specific boulder attribute")
    @GetMapping("/attributes")
    public List<AttributeStatsResponseDTO> getProgressByAttribute(
        Authentication authentication,
        @RequestParam BoulderAttribute attributeType
    ) {
        User user = getCurrentUser(authentication);

        return progressService.getProgressByAttribute(user, attributeType);
    }

    /**
     * Retrieves progress statistics filtered by optional boulder attributes and grade range.
     *
     * <p>Only the supplied filters are applied. Omitted parameters are treated as unrestricted.
     *
     * @param authentication authentication information of the current request
     * @param gripType optional grip type filter
     * @param wallAngle optional wall angle filter
     * @param climbingStyle optional climbing style filter
     * @param routeCharacter optional route character filter
     * @param minGrade optional minimum grade
     * @param maxGrade optional maximum grade
     * @return progress statistics matching the supplied filters
     */
    @Operation(summary = "Get progress statistics filtered by boulder attributes and grade range")
    @GetMapping("/filter")
    public FilteredProgressDTO getProgressByFilters(
        Authentication authentication,
        @RequestParam(required = false) GripType gripType,
        @RequestParam(required = false) WallAngle wallAngle,
        @RequestParam(required = false) ClimbingStyle climbingStyle,
        @RequestParam(required = false) RouteCharacter routeCharacter,
        @RequestParam(required = false) Grade minGrade,
        @RequestParam(required = false) Grade maxGrade
    ) {
        User user = getCurrentUser(authentication);

        return progressService.getProgressByFilters(
            user,
            gripType,
            wallAngle,
            climbingStyle,
            routeCharacter,
            minGrade,
            maxGrade
        );
    }

    /**
     * Retrieves the number of matching boulders for each available filter option.
     *
     * <p>For each filter category, the currently selected filter from that category is ignored,
     * while the other supplied filters remain active. This allows the frontend to display
     * matching result counts for alternative filter options.
     *
     * @param authentication authentication information of the current request
     * @param gripType currently selected grip type
     * @param wallAngle currently selected wall angle
     * @param climbingStyle currently selected climbing style
     * @param routeCharacter currently selected route character
     * @param minGrade currently selected minimum grade
     * @param maxGrade currently selected maximum grade
     * @return matching boulder counts for the available filter options
     */
    @Operation(
        summary = "Get matching boulder counts for available filter options",
        description = "For each filter category, its currently selected value is ignored while all " +
            "other selected filters remain active."
    )
    @GetMapping("/filter-options")
    public ProgressFilterCountResponseDTO getFilterOptionCounts(
        Authentication authentication,
        @RequestParam(required = false) GripType gripType,
        @RequestParam(required = false) WallAngle wallAngle,
        @RequestParam(required = false) ClimbingStyle climbingStyle,
        @RequestParam(required = false) RouteCharacter routeCharacter,
        @RequestParam(required = false) Grade minGrade,
        @RequestParam(required = false) Grade maxGrade
    ) {
        User user = getCurrentUser(authentication);

        return progressService.getFilterOptionCounts(
            user,
            gripType,
            wallAngle,
            climbingStyle,
            routeCharacter,
            minGrade,
            maxGrade
        );
    }

    /**
     * Retrieves an analysis of the authenticated user's climbing strengths and weaknesses.
     *
     * @param authentication authentication information of the current request
     * @return the user's strengths and weaknesses
     */
    @Operation(summary = "Get the strengths and weaknesses of the authenticated user")
    @GetMapping("/strengths-weaknesses")
    public StrengthWeaknessResponseDTO getStrengthsAndWeaknesses(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return progressService.getStrengthsAndWeaknesses(user);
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
     * Retrieves climbing progress over time, grouped by training session.
     *
     * @param authentication authentication information of the current request
     * @return climbing progress statistics over time
     */
    @Operation(summary = "Get climbing progress over time for each training session")
    @GetMapping("/timeline/over-time")
    public ProgressOverTimeResponseDTO getProgressOverTime(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return progressOverTimeService.getProgressOverTime(user);
    }
}
