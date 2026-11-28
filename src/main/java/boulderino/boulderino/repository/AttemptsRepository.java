package boulderino.boulderino.repository;

import boulderino.boulderino.entity.Attempts;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.Session;
import boulderino.boulderino.entity.User;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for accessing and managing attempts.
 *
 * <p>Provides database operations for retrieving attempts,
 * checking existing records, and calculating climbing statistics.
 * Also supplies aggregated data used for dashboards and
 * individual boulder performance evaluations.</p>
 */
public interface AttemptsRepository extends JpaRepository<Attempts, Long> {
    List<Attempts> findBySessionUser(User user);

    List<Attempts> findBySession(Session session);

    List<Attempts> findBySessionIdAndSessionUser(Long sessionId, User user);

    boolean existsByBoulderAndSessionUser(Boulder boulder, User user);

    List<Attempts> findByBoulder(Boulder boulder);

    List<Attempts> findByBoulderIn(List<Boulder> boulders);

    /**
     * Retrieves aggregated attempt statistics for the given boulders.
     *
     * <p>Groups attempt records by boulder and calculates the total
     * number of tries, completed attempts, and reached zones.</p>
     *
     * @param boulders the boulders for which statistics are calculated
     * @return aggregated attempt statistics for each boulder
     *
     * @implNote Zone and completion counts are based on attempt records,
     * not on unique boulders or unique zone achievements.
     */
    @Query(
        """
            SELECT
                a.boulder.id AS boulderId,
                COALESCE(SUM(a.tries), 0) AS totalTries,
                COALESCE(SUM(CASE WHEN a.done = true THEN 1 ELSE 0 END), 0) AS totalTops,
                COALESCE(SUM(CASE WHEN a.zone = true THEN 1 ELSE 0 END), 0) AS totalZones
            FROM Attempts a
            WHERE a.boulder IN :boulders
            GROUP BY a.boulder.id
        """
    )
    List<BoulderAttemptsStats> getStatsForBoulders(@Param("boulders") List<Boulder> boulders);

    /**
     * Counts distinct boulders successfully completed by a user
     * within a specified date range.
     *
     * <p>Only boulders with at least one completed attempt are counted.
     * Each boulder is counted only once, regardless of how many
     * successful attempts were recorded.</p>
     *
     * @param user the user whose completed boulders are counted
     * @param startDate the beginning of the date range (inclusive)
     * @param endDate the end of the date range (inclusive)
     * @return the number of distinct completed boulders
     */
    @Query(
        """
        SELECT COUNT(DISTINCT a.boulder.id)
        FROM Attempts a
        WHERE a.session.user = :user
        AND a.session.date BETWEEN :startDate AND :endDate
        AND a.done = true
        """
    )
    long countUniqueTopsLastThirtyDays(
        @Param("user") User user,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    /**
     * Counts distinct boulders that have not been marked as first ascents
     * within a specified date range.
     *
     * @param user the user whose boulders are counted
     * @param startDate the beginning of the date range (inclusive)
     * @param endDate the end of the date range (inclusive)
     * @return the number of distinct boulders without a first ascent
     *
     * @implNote This query does not check whether the boulder was
     * successfully completed or is still an active project.
     */
    @Query(
        """
            SELECT COUNT(DISTINCT a.boulder.id)
            FROM Attempts a
            WHERE a.session.user = :user
            AND a.session.date BETWEEN :startDate AND :endDate
            AND a.boulder.firstAscent = false
        """
    )
    long countUniqueProjectsLastThirtyDays(
        @Param("user") User user,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    /**
     * Calculates the total number of tries recorded by a user
     * within a specified date range.
     *
     * @param user the user whose attempts are counted
     * @param startDate the beginning of the date range (inclusive)
     * @param endDate the end of the date range (inclusive)
     * @return the total number of tries
     */
    @Query(
        """
            SELECT COALESCE(SUM(a.tries), 0)
            FROM Attempts a
            WHERE a.session.user = :user
            AND a.session.date BETWEEN :startDate AND :endDate
        """
    )
    long sumTriesLastThirtyDays(
        @Param("user") User user,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    /**
     * Retrieves all distinct training sessions in which a user
     * attempted a specific boulder.
     *
     * <p>Results are ordered by session date in descending order.
     * Sessions with the same date are ordered by ID in descending order.</p>
     *
     * @param boulder the boulder whose training sessions are retrieved
     * @param user the user whose sessions are considered
     * @return distinct sessions containing attempts on the specified boulder
     */
    @Query(
        """
            SELECT DISTINCT a.session
            FROM Attempts a
            WHERE a.boulder = :boulder
            AND a.session.user = :user
            ORDER BY a.session.date DESC, a.session.id DESC
        """
    )
    List<Session> findSessionsByBoulderAndUser(@Param("boulder") Boulder boulder, @Param("user") User user);
}
