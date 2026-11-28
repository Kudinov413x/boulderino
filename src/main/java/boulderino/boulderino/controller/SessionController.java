package boulderino.boulderino.controller;

import boulderino.boulderino.dto.SessionCreateDTO;
import boulderino.boulderino.dto.SessionDetailsResponseDTO;
import boulderino.boulderino.dto.SessionNotesDTO;
import boulderino.boulderino.dto.SessionResponseDTO;
import boulderino.boulderino.dto.SessionUpdateDTO;
import boulderino.boulderino.entity.Session;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.UserRepository;
import boulderino.boulderino.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for managing the authenticated user's bouldering sessions.
 *
 * <p>Provides endpoints for creating, retrieving, updating, and deleting sessions,
 * as well as accessing session details, notes, and related attempts.
 *
 * <p>All endpoints require JWT-based authentication.
 */
@RestController
@RequestMapping("/sessions")
@SecurityRequirement(name = "bearerAuth")
public class SessionController {

    private final SessionService sessionService;
    private final UserRepository userRepository;

    public SessionController(SessionService sessionService, UserRepository userRepository) {
        this.sessionService = sessionService;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves all sessions belonging to the authenticated user.
     *
     * @param authentication authentication information of the current request
     * @return a list of the user's sessions
     */
    @Operation(summary = "Show all sessions of the logged-in user")
    @GetMapping
    public List<SessionResponseDTO> getAllSessions(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return sessionService.getAllSessionsByUser(user);
    }

    /**
     * Retrieves all sessions created by the authenticated user on the current day.
     *
     * @param authentication authentication information of the current request
     * @return a list of today's sessions
     */
    @Operation(summary = "Show all sessions of an user with that have been created today")
    @GetMapping("/today")
    public List<SessionResponseDTO> getTodaySessions(Authentication authentication) {
        User user = getCurrentUser(authentication);
        return sessionService.getTodaySessions(user);
    }

    /**
     * Retrieves a specific session belonging to the authenticated user.
     *
     * @param id the ID of the session
     * @param authentication authentication information of the current request
     * @return the requested session
     */
    @Operation(summary = "Search for a specific session by its Id")
    @GetMapping("/{id}")
    public SessionResponseDTO getSessionById(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return sessionService.getSessionById(id, user);
    }

    /**
     * Creates a new session for the authenticated user.
     *
     * @param request the session creation data
     * @param authentication authentication information of the current request
     * @return the created session
     */
    @Operation(summary = "Create a new Session")
    @PostMapping
    public Session createSession(@Valid @RequestBody SessionCreateDTO request, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return sessionService.createSession(request, user);
    }

    /**
     * Updates an existing session belonging to the authenticated user.
     *
     * @param id the ID of the session to update
     * @param request the updated session data
     * @param authentication authentication information of the current request
     * @return the updated session
     */
    @Operation(summary = "Update an existing Session")
    @PutMapping("/{id}")
    public SessionResponseDTO updateSession(
        @PathVariable Long id,
        @Valid @RequestBody SessionUpdateDTO request,
        Authentication authentication
    ) {
        User user = getCurrentUser(authentication);

        return sessionService.updateSession(id, request, user);
    }

    /**
     * Deletes a session belonging to the authenticated user.
     *
     * @param id the ID of the session to delete
     * @param authentication authentication information of the current request
     */
    @Operation(summary = "Delete a Session")
    @DeleteMapping("/{id}")
    public void deleteSession(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);

        sessionService.deleteSession(id, user);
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
     * Retrieves all attempts and associated boulder details of a specific session.
     *
     * @param sessionId the ID of the session
     * @param authentication authentication information of the current request
     * @return a list of attempt and boulder details for the session
     */
    @Operation(summary = "Show all attempts and boulder details of a specific session")
    @GetMapping("/{sessionId}/details")
    public List<SessionDetailsResponseDTO> getSessionDetails(
        @PathVariable Long sessionId,
        Authentication authentication
    ) {
        User user = getCurrentUser(authentication);

        return sessionService.getSessionDetails(sessionId, user);
    }

    /**
     * Resets the name of a session to its default value.
     *
     * @param id the ID of the session
     * @param authentication authentication information of the current request
     * @return the updated session
     */
    @Operation(summary = "Reset the name of a session")
    @PutMapping("/{id}/reset-name")
    public SessionResponseDTO resetSessionName(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return sessionService.resetSessionName(id, user);
    }

    /**
     * Retrieves the most recent session that was not created today.
     *
     * @param authentication authentication information of the current request
     * @return the latest session, or an empty response if no matching session exists
     */
    @Operation(summary = "Get the latest session that isn't today")
    @GetMapping("/latest")
    public ResponseEntity<SessionResponseDTO> getLatestSession(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return sessionService
            .getLatestSessionExceptToday(user)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /**
     * Retrieves all sessions containing attempts for a specific boulder.
     *
     * @param boulderId the ID of the boulder
     * @param authentication authentication information of the current request
     * @return a list of sessions containing attempts for the specified boulder
     */
    @Operation(summary = "Show all sessions containing attempts for a specific boulder")
    @GetMapping("/boulder/{boulderId}")
    public List<SessionResponseDTO> getSessionsByBoulder(@PathVariable Long boulderId, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return sessionService.getSessionsByBoulder(boulderId, user);
    }

    /**
     * Retrieves the notes associated with a specific session.
     *
     * @param id the ID of the session
     * @param authentication authentication information of the current request
     * @return the session notes
     */
    @Operation(summary = "Get notes of a specific session")
    @GetMapping("/{id}/notes")
    public SessionNotesDTO getSessionNotes(@PathVariable Long id, Authentication authentication) {
        User user = getCurrentUser(authentication);

        return sessionService.getSessionNotes(id, user);
    }

    /**
     * Updates the notes associated with a specific session.
     *
     * @param id the ID of the session
     * @param request the updated session notes
     * @param authentication authentication information of the current request
     * @return the updated session notes
     */
    @Operation(summary = "Save notes of a specific session")
    @PutMapping("/{id}/notes")
    public SessionNotesDTO updateSessionNotes(
        @PathVariable Long id,
        @RequestBody SessionNotesDTO request,
        Authentication authentication
    ) {
        User user = getCurrentUser(authentication);

        return sessionService.updateSessionNotes(id, request, user);
    }
}
