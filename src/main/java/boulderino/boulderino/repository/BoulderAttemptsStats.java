package boulderino.boulderino.repository;

/**
 * Projection containing aggregated attempt statistics for a boulder.
 *
 * <p>Used by repository queries to retrieve the total number of tries,
 * completed tops, and reached zones for an individual boulder.</p>
 */
public interface BoulderAttemptsStats {
    Long getBoulderId();
    Integer getTotalTries();
    Long getTotalTops();
    Long getTotalZones();
}
