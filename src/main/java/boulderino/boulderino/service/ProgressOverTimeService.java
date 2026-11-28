package boulderino.boulderino.service;

import boulderino.boulderino.dto.ProgressOverTimePointDTO;
import boulderino.boulderino.dto.ProgressOverTimeResponseDTO;
import boulderino.boulderino.entity.Attempts;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.Grade;
import boulderino.boulderino.entity.Session;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.AttemptsRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Service for calculating a user's climbing progress over time.
 *
 * <p>Evaluates attempts grouped by session and determines the highest completed grade,
 * highest flash grade, and highest grade with a zone but without a top for each session.
 */
@Service
public class ProgressOverTimeService {

    private final AttemptsRepository attemptsRepository;

    public ProgressOverTimeService(AttemptsRepository attemptsRepository) {
        this.attemptsRepository = attemptsRepository;
    }

    /**
     * Calculates the climbing progress of a user for each session.
     *
     * <p>Sessions are evaluated individually to determine the highest topped grade,
     * flash grade, and project grade where a zone was reached without topping the boulder.
     * The resulting progress points are sorted chronologically.
     *
     * @param user the user whose progress is to be evaluated
     * @return a response containing the chronological progress data for each session
     */
    public ProgressOverTimeResponseDTO getProgressOverTime(User user) {
        List<Attempts> attempts = attemptsRepository.findBySessionUser(user);

        // group attempts by sessions
        Map<Long, List<Attempts>> attemptsBySession = new HashMap<>();
        Map<Long, Session> sessionsById = new HashMap<>();

        for (Attempts attempt : attempts) {
            Session session = attempt.getSession();
            if (session == null || session.getId() == null) {
                continue;
            }
            attemptsBySession.computeIfAbsent(session.getId(), id -> new ArrayList<>()).add(attempt);
            sessionsById.put(session.getId(), session);
        }

        List<ProgressOverTimePointDTO> points = new ArrayList<>();

        for (Map.Entry<Long, List<Attempts>> entry : attemptsBySession.entrySet()) {
            Session session = sessionsById.get(entry.getKey());
            if (session.getDate() == null) {
                continue;
            }
            List<Attempts> sessionAttempts = entry.getValue();
            Grade maxGrade = null;
            Grade maxFlashGrade = null;
            Grade maxProjectZoneGrade = null;
            // Boulder, that have been topped in this session
            Map<Long, Boolean> toppedByBoulder = new HashMap<>();

            for (Attempts attempt : sessionAttempts) {
                Boulder boulder = attempt.getBoulder();
                if (boulder == null || boulder.getGrade() == null) {
                    continue;
                }
                Long boulderId = boulder.getId();
                if (boulderId == null) {
                    continue;
                }
                if (attempt.isDone()) {
                    toppedByBoulder.put(boulderId, true);
                    maxGrade = higherGrade(maxGrade, boulder.getGrade());
                }
                // a succesfull attempt with only one trie is a flash
                //TODO: has to be tested, wether Session flashes or overall flash is more appropriate for this.
                if (attempt.isDone() && attempt.getTries() == 1) {
                    maxFlashGrade = higherGrade(maxFlashGrade, boulder.getGrade());
                }
            }
            // highest reached zone within this session, that hasn't been topped
            for (Attempts attempt : sessionAttempts) {
                Boulder boulder = attempt.getBoulder();
                if (boulder == null || boulder.getGrade() == null) {
                    continue;
                }
                Long boulderId = boulder.getId();
                if (boulderId == null) {
                    continue;
                }
                boolean topped = Boolean.TRUE.equals(toppedByBoulder.get(boulderId));
                if (attempt.isZone() && !topped) {
                    maxProjectZoneGrade = higherGrade(maxProjectZoneGrade, boulder.getGrade());
                }
            }
            points.add(
                new ProgressOverTimePointDTO(
                    session.getDate(),

                    displayName(maxGrade),
                    gradeValue(maxGrade),

                    displayName(maxFlashGrade),
                    gradeValue(maxFlashGrade),

                    displayName(maxProjectZoneGrade),
                    gradeValue(maxProjectZoneGrade)
                )
            );
        }
        points.sort(Comparator.comparing(ProgressOverTimePointDTO::getDate));
        return new ProgressOverTimeResponseDTO(points);
    }

    /**
     * Compares two grades and returns the higher one.
     *
     * <p>Grades are compared using their enum ordinal values.
     *
     * @param current the currently highest grade
     * @param candidate the grade to compare against the current grade
     * @return the higher grade, or the candidate if no current grade exists
     */
    private Grade higherGrade(Grade current, Grade candidate) {
        if (current == null || candidate.ordinal() > current.ordinal()) {
            return candidate;
        }

        return current;
    }

    /**
     * Returns the display name of a grade.
     *
     * @param grade the grade to convert
     * @return the grade's display name, or {@code null} if no grade exists
     */
    private String displayName(Grade grade) {
        return grade == null ? null : grade.getDisplayName();
    }

    /**
     * Converts a grade into its numeric value based on its enum ordinal.
     *
     * @param grade the grade to convert
     * @return the numeric grade value starting at one, or {@code null} if no grade exists
     */
    private Integer gradeValue(Grade grade) {
        return grade == null ? null : grade.ordinal() + 1;
    }
}
