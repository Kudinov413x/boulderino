package boulderino.boulderino.service;

import boulderino.boulderino.dto.SessionStatsDTO;
import boulderino.boulderino.entity.Attempts;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.Grade;
import boulderino.boulderino.entity.Session;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.AttemptsRepository;
import boulderino.boulderino.repository.BoulderRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Classifies climbing sessions based on their activity and performance statistics.
 *
 * <p>Sessions can receive multiple labels, such as high-volume, project, limit,
 * flash, technique, or fun. If no classification criteria are met, the default
 * label is assigned.
 */
@Service
public class SessionClassificationService {

    public static final String HIGH_VOLUME = "HIGH_VOLUME";
    public static final String PROJECT = "PROJECT";
    public static final String LIMIT = "LIMIT";
    public static final String FLASHES = "FLASHES";
    public static final String TECHNIQUE = "TECHNIQUE";
    public static final String FUN = "FUN";
    public static final String DEFAULT = "DEFAULT";

    private static final int HIGH_VOLUME_MIN_BOULDERS = 12;
    private static final int PROJECT_MIN_TRIES = 6;
    private static final int FUN_MAX_TRIES = 6;
    private static final int FUN_MIN_GRADE_DIFFERENCE = 3;

    private static final double HIGH_VOLUME_MIN_SUCCESS_RATE = 60.0;
    private static final double FLASHES_MIN_RATE = 60.0;
    private static final double TECHNIQUE_MIN_RATE = 60.0;
    private static final double LIMIT_MAX_SUCCESS_RATE = 40.0;

    private final AttemptsRepository attemptsRepository;
    private final BoulderRepository boulderRepository;

    /**
     * Creates the service with the repositories required for session classification.
     *
     * @param attemptsRepository repository for accessing climbing attempts
     * @param boulderRepository repository for accessing a user's boulders
     */
    public SessionClassificationService(AttemptsRepository attemptsRepository, BoulderRepository boulderRepository) {
        this.attemptsRepository = attemptsRepository;
        this.boulderRepository = boulderRepository;
    }

    /**
     * Determines all classification labels that apply to a climbing session.
     *
     * @param session the session to classify
     * @param sessionAttempts the attempts recorded during the session
     * @param stats the calculated statistics for the session
     * @param user the user who completed the session
     * @return a list of applicable classification labels, or the default label
     */
    public List<String> classify(Session session, List<Attempts> sessionAttempts, SessionStatsDTO stats, User user) {
        List<String> labels = new ArrayList<>();

        if (isHighVolume(stats)) {
            labels.add(HIGH_VOLUME);
        }

        if (hasProject(sessionAttempts)) {
            labels.add(PROJECT);
        }

        if (isLimit(session, sessionAttempts, stats, user)) {
            labels.add(LIMIT);
        }

        if (isFlashSession(stats)) {
            labels.add(FLASHES);
        }

        if (isTechniqueSession(session, sessionAttempts)) {
            labels.add(TECHNIQUE);
        }

        if (isFunSession(sessionAttempts)) {
            labels.add(FUN);
        }

        if (labels.isEmpty()) {
            labels.add(DEFAULT);
        }

        return labels;
    }

    /**
     * Checks whether a session meets the high-volume criteria.
     *
     * @param stats the session statistics
     * @return {@code true} if the session contains enough boulders and has a
     *         sufficiently high success rate
     */
    private boolean isHighVolume(SessionStatsDTO stats) {
        return (
            stats.getSessionBoulders() >= HIGH_VOLUME_MIN_BOULDERS &&
            stats.getSuccessRate() >= HIGH_VOLUME_MIN_SUCCESS_RATE
        );
    }

    /**
     * Checks whether the session contains at least one project requiring
     * the configured minimum number of tries.
     *
     * @param attempts the attempts recorded during the session
     * @return {@code true} if at least one attempt record meets the project threshold
     */
    private boolean hasProject(List<Attempts> attempts) {
        return attempts.stream().anyMatch(attempt -> attempt.getTries() >= PROJECT_MIN_TRIES);
    }

    /**
     * Determines whether the session qualifies as a limit session.
     *
     * <p>The session must have a sufficiently low success rate and include
     * an attempt on a boulder at or above the grade threshold derived from
     * the user's previous personal maximum.
     *
     * @param session the session to evaluate
     * @param attempts the attempts recorded during the session
     * @param stats the session statistics
     * @param user the user whose previous personal maximum is considered
     * @return {@code true} if the session meets the limit-session criteria
     */
    private boolean isLimit(Session session, List<Attempts> attempts, SessionStatsDTO stats, User user) {
        if (stats.getSuccessRate() > LIMIT_MAX_SUCCESS_RATE) {
            return false;
        }

        Grade personalMaxGrade = getPersonalMaxGradeBeforeSession(session, user);

        if (personalMaxGrade == null) {
            return false;
        }

        int targetGradeIndex = personalMaxGrade.ordinal() - 1;

        if (targetGradeIndex < 0) {
            return false;
        }

        return attempts
            .stream()
            .map(Attempts::getBoulder)
            .filter(boulder -> boulder != null)
            .map(Boulder::getGrade)
            .filter(grade -> grade != null)
            .anyMatch(grade -> grade.ordinal() >= targetGradeIndex);
    }

    /**
     * Finds the highest grade the user had completed before the given session.
     *
     * @param session the session whose date defines the cutoff
     * @param user the user whose completed boulders are considered
     * @return the highest previously completed grade, or {@code null} if none exists
     */
    private Grade getPersonalMaxGradeBeforeSession(Session session, User user) {
        return boulderRepository
            .findByUser(user)
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .filter(boulder -> boulder.getFirstAscentDate() != null)
            .filter(boulder -> boulder.getFirstAscentDate().isBefore(session.getDate()))
            .map(Boulder::getGrade)
            .filter(grade -> grade != null)
            .max(Comparator.comparingInt(Enum::ordinal))
            .orElse(null);
    }

    /**
     * Checks whether the session meets the minimum flash-rate threshold.
     *
     * @param stats the session statistics
     * @return {@code true} if the flash rate reaches the configured threshold
     */
    private boolean isFlashSession(SessionStatsDTO stats) {
        return stats.getFlashRate() >= FLASHES_MIN_RATE;
    }

    /**
     * Checks whether the session qualifies as a technique session.
     *
     * <p>Only distinct boulders with at least one recorded try are considered.
     * The classification is based on the proportion of these boulders that
     * had already been completed before the session.
     *
     * @param session the session to evaluate
     * @param attempts the attempts recorded during the session
     * @return {@code true} if the proportion of previously completed boulders
     *         reaches the configured threshold
     */
    private boolean isTechniqueSession(Session session, List<Attempts> attempts) {
        List<Boulder> boulders = attempts
            .stream()
            .filter(attempt -> attempt.getTries() >= 1)
            .map(Attempts::getBoulder)
            .filter(Objects::nonNull)
            .collect(Collectors.toMap(Boulder::getId, boulder -> boulder, (existing, duplicate) -> existing))
            .values()
            .stream()
            .toList();

        if (boulders.isEmpty()) {
            return false;
        }

        long previouslyToppedBoulders = boulders
            .stream()
            .filter(boulder -> boulder.getFirstAscentDate() != null)
            .filter(boulder -> boulder.getFirstAscentDate().isBefore(session.getDate()))
            .count();

        double rate = ((double) previouslyToppedBoulders / boulders.size()) * 100;

        return rate >= TECHNIQUE_MIN_RATE;
    }

    /**
     * Checks whether the session qualifies as a fun session.
     *
     * <p>The session must include boulders from a sufficiently wide grade range,
     * and no attempt record may exceed the configured maximum number of tries.
     *
     * @param attempts the attempts recorded during the session
     * @return {@code true} if both the grade range and try-count criteria are met
     */
    private boolean isFunSession(List<Attempts> attempts) {
        List<Grade> grades = attempts
            .stream()
            .filter(attempt -> attempt.getTries() >= 1)
            .map(Attempts::getBoulder)
            .filter(boulder -> boulder != null)
            .map(Boulder::getGrade)
            .filter(grade -> grade != null)
            .distinct()
            .toList();

        if (grades.size() < 2) {
            return false;
        }

        int minGrade = grades.stream().mapToInt(Enum::ordinal).min().orElse(0);
        int maxGrade = grades.stream().mapToInt(Enum::ordinal).max().orElse(0);
        boolean sufficientGradeDifference = maxGrade - minGrade >= FUN_MIN_GRADE_DIFFERENCE;
        boolean maxTriesNotExceeded = attempts.stream().allMatch(attempt -> attempt.getTries() <= FUN_MAX_TRIES);

        return sufficientGradeDifference && maxTriesNotExceeded;
    }
}
