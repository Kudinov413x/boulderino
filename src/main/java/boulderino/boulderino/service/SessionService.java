package boulderino.boulderino.service;

import boulderino.boulderino.dto.SessionCreateDTO;
import boulderino.boulderino.dto.SessionDetailsResponseDTO;
import boulderino.boulderino.dto.SessionNotesDTO;
import boulderino.boulderino.dto.SessionResponseDTO;
import boulderino.boulderino.dto.SessionUpdateDTO;
import boulderino.boulderino.entity.Attempts;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.Session;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.AttemptsRepository;
import boulderino.boulderino.repository.BoulderRepository;
import boulderino.boulderino.repository.SessionRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Provides operations for creating, retrieving, updating, and deleting climbing sessions.
 * Also handles session details, notes, and session-related queries.
 */
@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final AttemptsRepository attemptsRepository;
    private final BoulderRepository boulderRepository;

    /**
     * Creates the service with the repositories required to manage sessions and their attempts.
     *
     * @param sessionRepository repository for session persistence and queries
     * @param attemptsRepository repository for retrieving attempts associated with sessions
     * @param boulderRepository repository for retrieving boulders
     */
    public SessionService(
        SessionRepository sessionRepository,
        AttemptsRepository attemptsRepository,
        BoulderRepository boulderRepository
    ) {
        this.sessionRepository = sessionRepository;
        this.attemptsRepository = attemptsRepository;
        this.boulderRepository = boulderRepository;
    }

    /**
     * Retrieves all sessions belonging to a user, ordered by date and ID in descending order.
     *
     * @param user the user whose sessions should be retrieved
     * @return a list of session response DTOs
     */
    public List<SessionResponseDTO> getAllSessionsByUser(User user) {
        return sessionRepository.findByUserOrderByDateDescIdDesc(user).stream().map(this::toResponseDTO).toList();
    }

    /**
     * Retrieves a specific session belonging to a user.
     *
     * @param id the ID of the session
     * @param user the user who owns the session
     * @return the session as a response DTO
     */
    public SessionResponseDTO getSessionById(Long id, User user) {
        Session session = getSessionEntityById(id, user);

        return toResponseDTO(session);
    }

    /**
     * Creates a new session for the specified user using the provided request data.
     * The session date is initialized to the current date.
     *
     * @param request the data required to create the session
     * @param user the user who owns the new session
     * @return the saved session entity
     */
    public Session createSession(SessionCreateDTO request, User user) {
        Session session = new Session();

        session.setDate(LocalDate.now());
        session.setLocation(request.getLocation());
        session.setName(request.getName());
        session.setUser(user);

        return sessionRepository.save(session);
    }

    /**
     * Updates the properties of an existing session.
     * Only fields provided with valid values in the request are changed.
     *
     * @param id the ID of the session to update
     * @param request the data containing the requested changes
     * @param user the user who owns the session
     * @return the updated session as a response DTO
     */
    public SessionResponseDTO updateSession(Long id, SessionUpdateDTO request, User user) {
        Session existingSession = getSessionEntityById(id, user);

        if (request.getDate() != null) {
            existingSession.setDate(request.getDate());
        }

        if (request.getLocation() != null && !request.getLocation().isBlank()) {
            existingSession.setLocation(request.getLocation());
        }

        if (request.getName() != null) {
            existingSession.setName(request.getName());
        }

        Session updatedSession = sessionRepository.save(existingSession);

        return toResponseDTO(updatedSession);
    }

    /**
     * Deletes a session belonging to the specified user.
     *
     * @param id the ID of the session to delete
     * @param user the user who owns the session
     */
    @Transactional
    public void deleteSession(Long id, User user) {
        Session existingSession = getSessionEntityById(id, user);

        sessionRepository.delete(existingSession);
    }

    /**
     * Converts a session entity into its corresponding response DTO.
     *
     * @param session the session entity to convert
     * @return the mapped session response DTO
     */
    private SessionResponseDTO toResponseDTO(Session session) {
        SessionResponseDTO response = new SessionResponseDTO();

        response.setId(session.getId());
        response.setName(session.getName());
        response.setDate(session.getDate());
        response.setLocation(session.getLocation());

        return response;
    }

    /**
     * Retrieves a session by its ID and verifies that it belongs to the specified user.
     *
     * @param id the ID of the session
     * @param user the user who must own the session
     * @return the matching session entity
     * @throws java.util.NoSuchElementException if the session does not exist or belongs to another user
     */
    private Session getSessionEntityById(Long id, User user) {
        return sessionRepository
            .findById(id)
            .filter(session -> session.getUser().equals(user))
            .orElseThrow();
    }

    /**
     * Resets the name of a session to null.
     *
     * @param id the ID of the session
     * @param user the user who owns the session
     * @return the updated session as a response DTO
     */
    public SessionResponseDTO resetSessionName(Long id, User user) {
        Session session = getSessionEntityById(id, user);
        session.setName(null);
        Session updatedSession = sessionRepository.save(session);
        return toResponseDTO(updatedSession);
    }

    /**
     * Retrieves detailed information about all attempts belonging to a session.
     * Verifies that the session belongs to the specified user before retrieving its attempts.
     *
     * @param sessionId the ID of the session
     * @param user the user who owns the session
     * @return a list of session detail response DTOs
     */
    public List<SessionDetailsResponseDTO> getSessionDetails(Long sessionId, User user) {
        sessionRepository
            .findById(sessionId)
            .filter(session -> session.getUser().equals(user))
            .orElseThrow();

        return attemptsRepository
            .findBySessionIdAndSessionUser(sessionId, user)
            .stream()
            .map(this::toSessionDetailsResponseDTO)
            .toList();
    }

    /**
     * Converts an attempt and its associated boulder into a session detail response DTO.
     *
     * @param attempt the attempt containing the session and boulder information
     * @return the mapped session detail response DTO
     */
    private SessionDetailsResponseDTO toSessionDetailsResponseDTO(Attempts attempt) {
        SessionDetailsResponseDTO response = new SessionDetailsResponseDTO();

        response.setAttemptId(attempt.getId());
        response.setTries(attempt.getTries());
        response.setZone(attempt.isZone());
        response.setDone(attempt.isDone());

        Boulder boulder = attempt.getBoulder();

        response.setBoulderId(boulder.getId());
        response.setBoulderName(boulder.getName());
        response.setGrade(boulder.getGrade());
        response.setGripType(boulder.getGripType());
        response.setWallAngle(boulder.getWallAngle());
        response.setRouteCharacter(boulder.getRouteCharacter());
        response.setClimbingStyle(boulder.getClimbingStyle());
        response.setFirstAscent(boulder.getFirstAscent());
        response.setFlashed(boulder.getFlashed());

        return response;
    }

    /**
     * Retrieves all sessions belonging to a user that have the current date.
     *
     * @param user the user whose sessions should be retrieved
     * @return a list of today's sessions as response DTOs
     */
    public List<SessionResponseDTO> getTodaySessions(User user) {
        return sessionRepository.findByUserAndDate(user, LocalDate.now()).stream().map(this::toResponseDTO).toList();
    }

    /**
     * Retrieves the most recent session before the current date.
     * This is used to display the latest previous session on the dashboard.
     *
     * @param user the user whose previous session should be retrieved
     * @return an optional containing the latest previous session, or empty if none exists
     */
    public Optional<SessionResponseDTO> getLatestSessionExceptToday(User user) {
        return sessionRepository
            .findFirstByUserAndDateBeforeOrderByDateDescIdDesc(user, LocalDate.now())
            .map(this::toResponseDTO);
    }

    /**
     * Finds all sessions in which the specified user has attempted a particular boulder.
     * Verifies that the boulder belongs to the user before retrieving the sessions.
     *
     * @param boulderId the ID of the boulder
     * @param user the user whose attempts should be considered
     * @return a list of sessions containing attempts for the specified boulder
     */
    public List<SessionResponseDTO> getSessionsByBoulder(Long boulderId, User user) {
        Boulder boulder = boulderRepository
            .findById(boulderId)
            .filter(b -> b.getUser().equals(user))
            .orElseThrow();

        return attemptsRepository
            .findSessionsByBoulderAndUser(boulder, user)
            .stream()
            .map(this::toResponseDTO)
            .toList();
    }

    /**
     * Retrieves the notes associated with a session.
     *
     * @param sessionId the ID of the session
     * @param user the user who owns the session
     * @return a DTO containing the session notes
     * @throws RuntimeException if the session cannot be found for the specified user
     */
    public SessionNotesDTO getSessionNotes(Long sessionId, User user) {
        Session session = sessionRepository
            .findByIdAndUser(sessionId, user)
            .orElseThrow(() -> new RuntimeException("Session not found"));

        SessionNotesDTO dto = new SessionNotesDTO();
        dto.setNotes(session.getNotes());

        return dto;
    }

    /**
     * Updates the notes associated with a session.
     *
     * @param sessionId the ID of the session
     * @param request the DTO containing the new notes
     * @param user the user who owns the session
     * @return a DTO containing the saved session notes
     * @throws RuntimeException if the session cannot be found for the specified user
     */
    public SessionNotesDTO updateSessionNotes(Long sessionId, SessionNotesDTO request, User user) {
        Session session = sessionRepository
            .findByIdAndUser(sessionId, user)
            .orElseThrow(() -> new RuntimeException("Session not found"));

        session.setNotes(request.getNotes());

        Session savedSession = sessionRepository.save(session);

        SessionNotesDTO dto = new SessionNotesDTO();
        dto.setNotes(savedSession.getNotes());

        return dto;
    }
}
