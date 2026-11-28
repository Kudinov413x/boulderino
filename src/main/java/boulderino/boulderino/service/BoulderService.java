package boulderino.boulderino.service;

import boulderino.boulderino.dto.BoulderCreateDTO;
import boulderino.boulderino.dto.BoulderResponseDTO;
import boulderino.boulderino.dto.BoulderUpdateDTO;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.AttemptsRepository;
import boulderino.boulderino.repository.BoulderAttemptsStats;
import boulderino.boulderino.repository.BoulderRepository;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Service responsible for managing boulders and their associated attempt statistics.
 *
 * <p>Provides operations for retrieving, creating, updating, and deleting
 * boulders belonging to users. Also handles the mapping of boulder entities
 * and attempt statistics into response DTOs.</p>
 */
@Service
public class BoulderService {

    private final BoulderRepository boulderRepository;
    private final AttemptsRepository attemptsRepository;

    public BoulderService(BoulderRepository boulderRepository, AttemptsRepository attemptsRepository) {
        this.boulderRepository = boulderRepository;
        this.attemptsRepository = attemptsRepository;
    }

    /**
     * Retrieves all boulders belonging to the specified user, including their
     * aggregated attempt statistics.
     *
     * <p>Statistics for all boulders are retrieved in a single query to avoid
     * unnecessary individual database queries.</p>
     *
     * @param user the user whose boulders should be retrieved
     * @return a list of boulder response DTOs, or an empty list if the user has no boulders
     */
    public List<BoulderResponseDTO> getAllBouldersByUser(User user) {
        List<Boulder> boulders = boulderRepository.findByUser(user);

        if (boulders.isEmpty()) {
            return List.of();
        }

        // Statistik für alle Boulder mit einer Query laden
        Map<Long, BoulderAttemptsStats> statsByBoulderId = attemptsRepository
            .getStatsForBoulders(boulders)
            .stream()
            .collect(java.util.stream.Collectors.toMap(BoulderAttemptsStats::getBoulderId, stats -> stats));

        return boulders
            .stream()
            .map(boulder -> toResponseDTO(boulder, statsByBoulderId.get(boulder.getId())))
            .toList();
    }

    /**
     * Retrieves a specific boulder belonging to the specified user, including
     * its attempt statistics.
     *
     * @param id the ID of the boulder
     * @param user the user requesting the boulder
     * @return the boulder represented as a response DTO
     * @throws java.util.NoSuchElementException if the boulder does not exist or does not belong to the user
     */
    public BoulderResponseDTO getBoulderById(Long id, User user) {
        Boulder boulder = boulderRepository
            .findById(id)
            .filter(b -> b.getUser().equals(user))
            .orElseThrow();

        BoulderAttemptsStats stats = attemptsRepository
            .getStatsForBoulders(List.of(boulder))
            .stream()
            .findFirst()
            .orElse(null);

        return toResponseDTO(boulder, stats);
    }

    /**
     * Creates a new boulder for the specified user using the provided data.
     *
     * @param request the data required to create the boulder
     * @param user the user who owns the boulder
     * @return the saved boulder entity
     */
    public Boulder createBoulder(BoulderCreateDTO request, User user) {
        Boulder boulder = new Boulder();

        boulder.setName(request.getName());
        boulder.setGrade(request.getGrade());
        boulder.setWallAngle(request.getWallAngle());
        boulder.setGripType(request.getGripType());
        boulder.setRouteCharacter(request.getRouteCharacter());
        boulder.setClimbingStyle(request.getClimbingStyle());
        boulder.setUser(user);

        return boulderRepository.save(boulder);
    }

    /**
     * Updates an existing boulder belonging to the specified user.
     *
     * <p>Only fields with non-null values are updated. The boulder name is
     * updated only if the provided value is not blank.</p>
     *
     * @param id the ID of the boulder to update
     * @param request the update data
     * @param user the user requesting the update
     * @return the updated boulder represented as a response DTO
     * @throws java.util.NoSuchElementException if the boulder does not exist or does not belong to the user
     */
    public BoulderResponseDTO updateBoulder(Long id, BoulderUpdateDTO request, User user) {
        Boulder existingBoulder = getBoulderEntityById(id, user);

        if (request.getName() != null && !request.getName().isBlank()) {
            existingBoulder.setName(request.getName());
        }

        if (request.getGrade() != null) {
            existingBoulder.setGrade(request.getGrade());
        }

        if (request.getWallAngle() != null) {
            existingBoulder.setWallAngle(request.getWallAngle());
        }

        if (request.getGripType() != null) {
            existingBoulder.setGripType(request.getGripType());
        }

        if (request.getRouteCharacter() != null) {
            existingBoulder.setRouteCharacter(request.getRouteCharacter());
        }

        if (request.getClimbingStyle() != null) {
            existingBoulder.setClimbingStyle(request.getClimbingStyle());
        }

        Boulder updatedBoulder = boulderRepository.save(existingBoulder);

        return toResponseDTO(updatedBoulder, null);
    }

    /**
     * Deletes a boulder belonging to the specified user.
     *
     * @param id the ID of the boulder to delete
     * @param user the user requesting the deletion
     * @throws java.util.NoSuchElementException if the boulder does not exist or does not belong to the user
     */
    @Transactional
    public void deleteBoulder(Long id, User user) {
        Boulder existingBoulder = getBoulderEntityById(id, user);

        boulderRepository.delete(existingBoulder);
    }

    /**
     * Converts a boulder entity and its optional attempt statistics into a
     * response DTO.
     *
     * <p>Maps the boulder's properties, progress indicators, and aggregated
     * attempt statistics. Missing statistics are represented by zero values.</p>
     *
     * @param boulder the boulder entity to convert
     * @param stats the aggregated attempt statistics, or null if unavailable
     * @return the response DTO containing the boulder data and statistics
     */
    private BoulderResponseDTO toResponseDTO(Boulder boulder, BoulderAttemptsStats stats) {
        BoulderResponseDTO response = new BoulderResponseDTO();

        // Boulder information
        response.setId(boulder.getId());
        response.setName(boulder.getName());
        response.setGrade(boulder.getGrade());
        response.setWallAngle(boulder.getWallAngle());
        response.setGripType(boulder.getGripType());
        response.setRouteCharacter(boulder.getRouteCharacter());
        response.setClimbingStyle(boulder.getClimbingStyle());

        // Boulder state
        response.setFirstAscent(Boolean.TRUE.equals(boulder.getFirstAscent()));
        response.setFirstAscentDate(boulder.getFirstAscentDate());
        response.setFlashed(Boolean.TRUE.equals(boulder.getFlashed()));

        // Attempts statistics
        if (stats != null) {
            response.setTotalTries(stats.getTotalTries() != null ? stats.getTotalTries() : 0);
            response.setTotalTops(stats.getTotalTops() != null ? stats.getTotalTops().intValue() : 0);
            response.setTotalZones(stats.getTotalZones() != null ? stats.getTotalZones().intValue() : 0);
        } else {
            response.setTotalTries(0);
            response.setTotalTops(0);
            response.setTotalZones(0);
        }
        return response;
    }

    /**
     * Retrieves a boulder entity if it belongs to the specified user.
     *
     * @param id the ID of the boulder
     * @param user the user requesting the boulder
     * @return the matching boulder entity
     * @throws java.util.NoSuchElementException if the boulder does not exist or does not belong to the user
     */
    private Boulder getBoulderEntityById(Long id, User user) {
        return boulderRepository
            .findById(id)
            .filter(boulder -> boulder.getUser().equals(user))
            .orElseThrow();
    }
}
