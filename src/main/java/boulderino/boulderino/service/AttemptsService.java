package boulderino.boulderino.service;

import boulderino.boulderino.dto.AttemptsCreateDTO;
import boulderino.boulderino.dto.AttemptsResponseDTO;
import boulderino.boulderino.entity.Attempts;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.Session;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.AttemptsRepository;
import boulderino.boulderino.repository.BoulderRepository;
import boulderino.boulderino.repository.SessionRepository;
import jakarta.transaction.Transactional;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Service responsible for managing attempts and maintaining related
 * progress information for boulders.
 *
 * <p>Provides operations for retrieving, creating, updating, and deleting
 * attempts, as well as recalculating first ascent and flash statistics.</p>
 */
@Service
public class AttemptsService {

    private final AttemptsRepository attemptsRepository;
    private final BoulderRepository boulderRepository;
    private final SessionRepository sessionRepository;

    public AttemptsService(
        AttemptsRepository attemptsRepository,
        BoulderRepository boulderRepository,
        SessionRepository sessionRepository
    ) {
        this.attemptsRepository = attemptsRepository;
        this.boulderRepository = boulderRepository;
        this.sessionRepository = sessionRepository;
    }

    /**
     * Retrieves all attempts belonging to the specified user.
     *
     * @param user the user whose attempts should be retrieved
     * @return a list of attempt response DTOs
     */
    public List<AttemptsResponseDTO> getAllAttemptsByUser(User user) {
        return attemptsRepository.findBySessionUser(user).stream().map(this::toResponseDTO).toList();
    }

    /**
     * Retrieves a specific attempt belonging to the specified user.
     *
     * @param id the ID of the attempt
     * @param user the user requesting the attempt
     * @return the attempt represented as a response DTO
     * @throws java.util.NoSuchElementException if the attempt does not exist or does not belong to the user
     */
    public AttemptsResponseDTO getAttemptById(Long id, User user) {
        Attempts attempts = getAttemptEntityById(id, user);

        return toResponseDTO(attempts);
    }

    // Absichtlich Entity zurückgeben:
    // zum Debuggen
    /**
     * Creates a new attempt for a session and a boulder belonging to
     * the specified user.
     *
     * <p>After saving the attempt, the associated boulder's first ascent and
     * flash progress is recalculated.</p>
     *
     * @param request the data required to create the attempt
     * @param user the user creating the attempt
     * @return the saved attempt entity
     * @throws java.util.NoSuchElementException if the session or boulder does not exist or does not belong to the user
     */
    public Attempts createAttempt(AttemptsCreateDTO request, User user) {
        Session session = sessionRepository
            .findById(request.getSessionId())
            .filter(s -> s.getUser().equals(user))
            .orElseThrow();

        Boulder boulder = boulderRepository
            .findById(request.getBoulderId())
            .filter(b -> b.getUser().equals(user))
            .orElseThrow();

        Attempts attempts = new Attempts();

        attempts.setTries(request.getTries());
        attempts.setDone(request.isDone());
        attempts.setZone(request.isZone());
        attempts.setSession(session);
        attempts.setBoulder(boulder);

        Attempts savedAttempt = attemptsRepository.save(attempts);

        updateFirstTryProgress(boulder);

        return savedAttempt;
    }

    /**
     * Updates an existing attempt with the provided values.
     *
     * <p>Only fields with non-null values are updated. If the associated
     * boulder changes, progress information for both the previous and the
     * new boulder is recalculated.</p>
     *
     * @param id the ID of the attempt to update
     * @param request the update data
     * @param user the user requesting the update
     * @return the updated attempt represented as a response DTO
     * @throws java.util.NoSuchElementException if the attempt does not exist, does not belong to the user, or the new boulder cannot be found
     */
    public AttemptsResponseDTO updateAttempt(Long id, AttemptsResponseDTO request, User user) {
        Attempts existingAttempt = getAttemptEntityById(id, user);
        Boulder oldBoulder = existingAttempt.getBoulder();

        if (request.getTries() != null) {
            existingAttempt.setTries(request.getTries());
        }
        if (request.getDone() != null) {
            existingAttempt.setDone(request.getDone());
        }
        if (request.getZone() != null) {
            existingAttempt.setZone(request.getZone());
        }
        if (request.getBoulderId() != null) {
            Boulder newBoulder = boulderRepository
                .findById(request.getBoulderId())
                .filter(b -> b.getUser().equals(user))
                .orElseThrow();
            existingAttempt.setBoulder(newBoulder);
        }

        Attempts updatedAttempt = attemptsRepository.save(existingAttempt);

        updateFirstTryProgress(oldBoulder);
        updateFirstTryProgress(updatedAttempt.getBoulder());

        return toResponseDTO(updatedAttempt);
    }

    /**
     * Deletes an attempt belonging to the specified user and recalculates the
     * associated boulder's progress information.
     *
     * @param id the ID of the attempt to delete
     * @param user the user requesting the deletion
     * @throws java.util.NoSuchElementException if the attempt does not exist or does not belong to the user
     */
    @Transactional
    public void deleteAttempt(Long id, User user) {
        Attempts existingAttempt = getAttemptEntityById(id, user);
        attemptsRepository.delete(existingAttempt);
        updateFirstTryProgress(existingAttempt.getBoulder());
    }

    /**
     * Converts an attempt entity into its corresponding response DTO.
     *
     * @param attempts the attempt entity to convert
     * @return the response DTO containing the attempt data
     */
    private AttemptsResponseDTO toResponseDTO(Attempts attempts) {
        AttemptsResponseDTO response = new AttemptsResponseDTO();

        response.setId(attempts.getId());
        response.setTries(attempts.getTries());
        response.setDone(attempts.isDone());
        response.setZone(attempts.isZone());
        response.setSessionId(attempts.getSession().getId());
        response.setBoulderId(attempts.getBoulder().getId());

        return response;
    }

    /**
     * Retrieves an attempt entity if it belongs to the specified user.
     *
     * @param id the ID of the attempt
     * @param user the user requesting the attempt
     * @return the matching attempt entity
     * @throws java.util.NoSuchElementException if the attempt does not exist or does not belong to the user
     */
    private Attempts getAttemptEntityById(Long id, User user) {
        return attemptsRepository
            .findById(id)
            .filter(attempt -> attempt.getSession().getUser().equals(user))
            .orElseThrow();
    }

    /**
     * Recalculates and updates the first ascent and flash status of a boulder
     * based on its associated attempts.
     *
     * <p>The earliest successful attempt determines the first ascent date.
     * A flash is recorded if the earliest attempt was completed on the first
     * try. If no attempts remain, all progress indicators are reset.</p>
     *
     * @param boulder the boulder whose progress information should be recalculated
     */
    private void updateFirstTryProgress(Boulder boulder) {
        List<Attempts> attempts = attemptsRepository.findByBoulder(boulder);

        //Für Delete
        if (attempts.isEmpty()) {
            boulder.setFirstAscent(false);
            boulder.setFirstAscentDate(null);
            boulder.setFlashed(false);
            boulderRepository.save(boulder);
            return;
        }

        // FIRST ASCENT
        Attempts firstSuccessfulAttempt = attempts
            .stream()
            .filter(attempt -> Boolean.TRUE.equals(attempt.isDone()))
            .min(Comparator.comparing(Attempts::getCreatedAt))
            .orElse(null);
        if (firstSuccessfulAttempt != null) {
            boulder.setFirstAscent(true);
            boulder.setFirstAscentDate(firstSuccessfulAttempt.getSession().getDate());
        } else {
            boulder.setFirstAscent(false);
            boulder.setFirstAscentDate(null);
        }

        // FLASH
        Attempts firstAttempt = attempts.stream().min(Comparator.comparing(Attempts::getCreatedAt)).orElseThrow();

        boolean isFlash = firstAttempt.getTries() == 1 && Boolean.TRUE.equals(firstAttempt.isDone());
        boulder.setFlashed(isFlash);

        boulderRepository.save(boulder);
    }

    /**
     * Recalculates first ascent and flash progress for every boulder belonging
     * to the specified user.
     *
     * @param user the user whose boulder progress should be recalculated
     */
    public void recalculateProgressForUser(User user) {
        List<Boulder> boulders = boulderRepository.findByUser(user);

        for (Boulder boulder : boulders) {
            updateFirstTryProgress(boulder);
        }
    }
}
