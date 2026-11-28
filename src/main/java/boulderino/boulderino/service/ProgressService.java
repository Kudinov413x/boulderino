package boulderino.boulderino.service;

import boulderino.boulderino.dto.AttributeStatsResponseDTO;
import boulderino.boulderino.dto.CompareAttributeDTO;
import boulderino.boulderino.dto.FilteredProgressDTO;
import boulderino.boulderino.dto.GradeDistributionDTO;
import boulderino.boulderino.dto.GradeDistributionResponseDTO;
import boulderino.boulderino.dto.GradeStatsResponseDTO;
import boulderino.boulderino.dto.MaxGradeOverTimeDTO;
import boulderino.boulderino.dto.ProgressFilterCountDTO;
import boulderino.boulderino.dto.ProgressFilterCountResponseDTO;
import boulderino.boulderino.dto.ProgressResponseDTO;
import boulderino.boulderino.dto.StrengthWeaknessDTO;
import boulderino.boulderino.dto.StrengthWeaknessResponseDTO;
import boulderino.boulderino.entity.Attempts;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.BoulderAttribute;
import boulderino.boulderino.entity.ClimbingStyle;
import boulderino.boulderino.entity.Grade;
import boulderino.boulderino.entity.GripType;
import boulderino.boulderino.entity.RouteCharacter;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.entity.WallAngle;
import boulderino.boulderino.repository.AttemptsRepository;
import boulderino.boulderino.repository.BoulderRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Service for calculating and analyzing a user's climbing progress.
 *
 * <p>Provides general progress statistics, grade-specific statistics, grade progression over time,
 * grade distributions, attribute-based progress, filtered progress, filter option counts, and
 * strengths and weaknesses.
 *
 * <p>Progress calculations are based on the user's boulders and recorded attempts.
 */
@Service
public class ProgressService {

    private final BoulderRepository boulderRepository;
    private final AttemptsRepository attemptsRepository;

    public ProgressService(BoulderRepository boulderRepository, AttemptsRepository attemptsRepository) {
        this.boulderRepository = boulderRepository;
        this.attemptsRepository = attemptsRepository;
    }

    /**
     * Calculates the general progress statistics of a user.
     *
     * @param user the user whose progress is to be calculated
     * @return a response containing the general progress statistics
     */
    public ProgressResponseDTO getProgress(User user) {
        ProgressContext context = createProgressContext(user);
        ProgressResponseDTO response = new ProgressResponseDTO();

        response.setMaxGrade(calculateMaxGrade(context));
        response.setAvgGrade(calculateAverageGrade(context));
        response.setFlashRate(calculateFlashRate(context));
        response.setTotalTriedBoulders(context.getTriedBoulders().size());
        response.setTotalToppedBoulders(calculateTotalToppedBoulders(context));
        response.setTotalSuccessRate(calculateTotalSuccessRate(context));

        return response;
    }

    /**
     * Calculates progress statistics for each grade the user has attempted.
     *
     * <p>Includes the number of attempted, topped, zoned, flashed, and open project boulders,
     * as well as success rates, flash rates, and average attempt counts.
     *
     * @param user the user whose grade-specific progress is to be calculated
     * @return a list of grade statistics for grades with attempted boulders
     */
    public List<GradeStatsResponseDTO> getGradeStats(User user) {
        ProgressContext context = createProgressContext(user);
        List<Boulder> boulders = context.getBoulders();

        return Arrays.stream(Grade.values())
            .filter(grade ->
                boulders
                    .stream()
                    .filter(boulder -> boulder.getGrade() == grade)
                    .anyMatch(boulder -> hasBeenTried(boulder, context))
            )
            .map(grade -> {
                GradeStatsResponseDTO response = new GradeStatsResponseDTO();
                response.setGrade(grade);

                long amountOfTriedBoulders = calculateTriedBouldersForGrade(boulders, grade, context);
                long amountOfTops = calculateTopsForGrade(boulders, grade, context);
                long amountOfZones = calculateZonesForGrade(boulders, grade, context);
                long amountOfFlashes = calculateFlashesForGrade(boulders, grade, context);
                response.setAmountOfTriedBoulders(amountOfTriedBoulders);
                response.setAmountOfTops(amountOfTops);
                response.setAmountOfZones(amountOfZones);
                response.setAmountOfFlashes(amountOfFlashes);
                response.setOpenProjects(amountOfTriedBoulders - amountOfTops);
                response.setSuccessRate(calculateSuccessRateForGrade(boulders, grade, context));
                response.setFlashRate(calculateFlashRateForGrade(boulders, grade, context));
                response.setAverageAttemptsUntilTop(calculateAverageAttemptsUntilTopForGrade(boulders, grade, context));
                response.setAverageTriesOnOpenProjects(
                    calculateAverageTriesOnOpenProjectsForGrade(boulders, grade, context)
                );

                return response;
            })
            .toList();
    }

    /**
     * Counts the boulders of a specific grade that the user has attempted.
     *
     * @param boulders the boulders to evaluate
     * @param grade the grade to filter by
     * @param context the progress context containing attempt data
     * @return the number of attempted boulders of the specified grade
     */
    private long calculateTriedBouldersForGrade(List<Boulder> boulders, Grade grade, ProgressContext context) {
        return boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> hasBeenTried(boulder, context))
            .count();
    }

    /**
     * Counts the topped boulders of a specific grade that the user has attempted.
     *
     * @param boulders the boulders to evaluate
     * @param grade the grade to filter by
     * @param context the progress context containing attempt data
     * @return the number of topped boulders of the specified grade
     */
    private long calculateTopsForGrade(List<Boulder> boulders, Grade grade, ProgressContext context) {
        return boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> hasBeenTried(boulder, context))
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .count();
    }

    /**
     * Counts the boulders of a specific grade where the user reached the zone but did not top.
     *
     * @param boulders the boulders to evaluate
     * @param grade the grade to filter by
     * @param context the progress context containing attempt data
     * @return the number of boulders with a zone but without a top
     */
    private long calculateZonesForGrade(List<Boulder> boulders, Grade grade, ProgressContext context) {
        return boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> {
                List<Attempts> attempts = context.getAttemptsByBoulder().getOrDefault(boulder, List.of());
                boolean hasZone = attempts.stream().anyMatch(Attempts::isZone);
                boolean hasTop = attempts.stream().anyMatch(Attempts::isDone);
                return hasZone && !hasTop;
            })
            .count();
    }

    /**
     * Counts the flashed boulders of a specific grade.
     *
     * @param boulders the boulders to evaluate
     * @param grade the grade to filter by
     * @param context the progress context containing attempt data
     * @return the number of flashed boulders of the specified grade
     */
    private long calculateFlashesForGrade(List<Boulder> boulders, Grade grade, ProgressContext context) {
        return boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> hasBeenTried(boulder, context))
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFlashed()))
            .count();
    }

    /**
     * Calculates the average number of attempts on open projects of a specific grade.
     *
     * @param boulders the boulders to evaluate
     * @param grade the grade to filter by
     * @param context the progress context containing attempt data
     * @return the average number of attempts on open projects, or {@code 0.0} if none exist
     */
    private double calculateAverageTriesOnOpenProjectsForGrade(
        List<Boulder> boulders,
        Grade grade,
        ProgressContext context
    ) {
        return boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> hasBeenTried(boulder, context))
            .filter(boulder -> !Boolean.TRUE.equals(boulder.getFirstAscent()))
            .mapToLong(boulder -> calculateTotalTriesForBoulder(boulder, context))
            .average()
            .orElse(0.0);
    }

    /**
     * Calculates the success rate for a specific grade.
     *
     * @param boulders the boulders to evaluate
     * @param grade the grade to filter by
     * @param context the progress context containing attempt data
     * @return the percentage of attempted boulders of the specified grade that were topped
     */
    private double calculateSuccessRateForGrade(List<Boulder> boulders, Grade grade, ProgressContext context) {
        long triedBoulders = boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> hasBeenTried(boulder, context))
            .count();

        if (triedBoulders == 0) {
            return 0.0;
        }

        long toppedBoulders = boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> hasBeenTried(boulder, context))
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .count();

        return ((double) toppedBoulders / triedBoulders) * 100;
    }

    /**
     * Determines the highest grade the user has topped.
     *
     * @param context the progress context containing the user's boulders
     * @return the display name of the highest topped grade, or {@code null} if none exists
     */
    private String calculateMaxGrade(ProgressContext context) {
        return context
            .getBoulders()
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .map(Boulder::getGrade)
            .max(this::compareGrades)
            .map(Grade::getDisplayName)
            .orElse(null);
    }

    /**
     * Calculates the progression of the user's highest topped grade over time.
     *
     * <p>A progress point is created whenever the user reaches a new highest grade.
     * Completed boulders are evaluated chronologically by their first ascent date.
     *
     * @param user the user whose grade progression is to be calculated
     * @return a chronological list of points representing new maximum grades
     */
    public List<MaxGradeOverTimeDTO> getMaxGradeOverTime(User user) {
        List<Boulder> completedBoulders = getCompletedBoulders(user)
            .stream()
            .filter(boulder -> boulder.getFirstAscentDate() != null)
            .sorted(Comparator.comparing(Boulder::getFirstAscentDate))
            .toList();

        List<MaxGradeOverTimeDTO> result = new ArrayList<>();

        Grade currentMaxGrade = null;

        for (Boulder boulder : completedBoulders) {
            if (currentMaxGrade == null || compareGrades(boulder.getGrade(), currentMaxGrade) > 0) {
                currentMaxGrade = boulder.getGrade();
                MaxGradeOverTimeDTO response = new MaxGradeOverTimeDTO();
                response.setDate(boulder.getFirstAscentDate());
                response.setMaxGrade(currentMaxGrade);
                result.add(response);
            }
        }
        return result;
    }

    /**
     * Determines the highest grade topped within a specified date range.
     *
     * <p>The start and end dates are inclusive.
     *
     * @param user the user whose progress is to be evaluated
     * @param startDate the beginning of the date range
     * @param endDate the end of the date range
     * @return the display name of the highest topped grade within the period,
     *         or {@code null} if no boulders were topped
     */
    public String getMaxGradeForPeriod(User user, LocalDate startDate, LocalDate endDate) {
        return getCompletedBoulders(user)
            .stream()
            .filter(boulder -> boulder.getFirstAscentDate() != null)
            .filter(boulder -> !boulder.getFirstAscentDate().isBefore(startDate))
            .filter(boulder -> !boulder.getFirstAscentDate().isAfter(endDate))
            .map(Boulder::getGrade)
            .max(this::compareGrades)
            .map(Grade::getDisplayName)
            .orElse(null);
    }

    /**
     * Calculates the average grade of all topped boulders.
     *
     * @param context the progress context containing the user's boulders
     * @return the display name of the grade closest to the average,
     *         or {@code null} if no boulders have been topped
     */
    private String calculateAverageGrade(ProgressContext context) {
        double averageValue = context
            .getBoulders()
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .map(Boulder::getGrade)
            .mapToInt(this::getGradeValue)
            .average()
            .orElse(0.0);

        if (averageValue == 0.0) {
            return null;
        }

        return getGradeFromValue(averageValue);
    }

    /**
     * Calculates the total number of recorded tries for a boulder.
     *
     * @param boulder the boulder whose attempts are to be counted
     * @param context the progress context containing attempt data
     * @return the total number of tries across all recorded attempts
     */
    private long calculateTotalTriesForBoulder(Boulder boulder, ProgressContext context) {
        return context
            .getAttemptsByBoulder()
            .getOrDefault(boulder, List.of())
            .stream()
            .mapToLong(Attempts::getTries)
            .sum();
    }

    /**
     * Counts the total number of topped boulders belonging to the user.
     *
     * @param context the progress context containing the user's boulders
     * @return the number of topped boulders
     */
    private long calculateTotalToppedBoulders(ProgressContext context) {
        return context
            .getBoulders()
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .count();
    }

    /**
     * Calculates the overall success rate across all attempted boulders.
     *
     * @param context the progress context containing the user's boulders
     * @return the percentage of attempted boulders that were topped,
     *         or {@code 0.0} if no boulders have been attempted
     */
    private double calculateTotalSuccessRate(ProgressContext context) {
        long totalTriedBoulders = context.getTriedBoulders().size();

        if (totalTriedBoulders == 0) {
            return 0.0;
        }

        long totalToppedBoulders = calculateTotalToppedBoulders(context);

        return ((double) totalToppedBoulders / totalTriedBoulders) * 100;
    }

    /**
     * Calculates the overall flash rate across all attempted boulders.
     *
     * @param context the progress context containing the user's boulders
     * @return the percentage of attempted boulders flashed,
     *         or {@code 0.0} if no boulders have been attempted
     */
    private double calculateFlashRate(ProgressContext context) {
        List<Boulder> triedBoulders = context.getTriedBoulders();

        if (triedBoulders.isEmpty()) {
            return 0.0;
        }

        long flashedBoulders = triedBoulders
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFlashed()))
            .count();

        return ((double) flashedBoulders / triedBoulders.size()) * 100;
    }

    /**
     * Calculates the flash rate for a specific grade.
     *
     * @param boulders the boulders to evaluate
     * @param grade the grade to filter by
     * @param context the progress context containing attempt data
     * @return the percentage of attempted boulders of the specified grade that were flashed
     */
    private double calculateFlashRateForGrade(List<Boulder> boulders, Grade grade, ProgressContext context) {
        List<Boulder> triedBoulders = boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> hasBeenTried(boulder, context))
            .toList();

        if (triedBoulders.isEmpty()) {
            return 0.0;
        }

        long flashedBoulders = triedBoulders
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFlashed()))
            .count();

        return ((double) flashedBoulders / triedBoulders.size()) * 100;
    }

    /**
     * Calculates how many tries were required to top a boulder.
     *
     * <p>Attempts are processed chronologically. The total number of tries is returned
     * once the first successful attempt is encountered.
     *
     * @param boulder the boulder whose attempts are to be evaluated
     * @param context the progress context containing attempt data
     * @return the number of tries up to and including the successful attempt,
     *         or {@code 0} if the boulder has not been topped
     */
    private long calculateAttemptsUntilTop(Boulder boulder, ProgressContext context) {
        List<Attempts> attempts = context
            .getAttemptsByBoulder()
            .getOrDefault(boulder, List.of())
            .stream()
            .sorted(Comparator.comparing(Attempts::getCreatedAt))
            .toList();

        long totalTries = 0;

        for (Attempts attempt : attempts) {
            totalTries += attempt.getTries();

            if (attempt.isDone()) {
                return totalTries;
            }
        }

        return 0;
    }

    /**
     * Retrieves all boulders completed by a user.
     *
     * @param user the user whose completed boulders are to be retrieved
     * @return a list of boulders marked as topped
     */
    private List<Boulder> getCompletedBoulders(User user) {
        return boulderRepository
            .findByUser(user)
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .toList();
    }

    /**
     * Calculates the average number of attempts required to top boulders of a specific grade.
     *
     * @param boulders the boulders to evaluate
     * @param grade the grade to filter by
     * @param context the progress context containing attempt data
     * @return the average number of attempts required to top the boulders,
     *         or {@code 0.0} if no topped boulders exist for the grade
     */
    private double calculateAverageAttemptsUntilTopForGrade(
        List<Boulder> boulders,
        Grade grade,
        ProgressContext context
    ) {
        return boulders
            .stream()
            .filter(boulder -> boulder.getGrade() == grade)
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .mapToLong(boulder -> calculateAttemptsUntilTop(boulder, context))
            .average()
            .orElse(0.0);
    }

    /**
     * Compares two climbing grades using their numeric grade values.
     *
     * @param grade1 the first grade
     * @param grade2 the second grade
     * @return a negative value if the first grade is lower,
     *         zero if both grades are equal,
     *         or a positive value if the first grade is higher
     */
    private int compareGrades(Grade grade1, Grade grade2) {
        return Integer.compare(getGradeValue(grade1), getGradeValue(grade2));
    }

    /**
     * Calculates the distribution of topped boulders across climbing grades.
     *
     * <p>For each grade with attempted boulders, the response contains the number of tops
     * and the percentage of all tops achieved at that grade.
     *
     * @param user the user whose grade distribution is to be calculated
     * @return a response containing the total number of tops and their grade distribution
     */
    public GradeDistributionResponseDTO getGradeDistribution(User user) {
        ProgressContext context = createProgressContext(user);
        List<Boulder> triedBoulders = context.getTriedBoulders();

        long totalTops = triedBoulders
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .count();

        List<GradeDistributionDTO> gradeDistribution = Arrays.stream(Grade.values())
            .filter(grade -> triedBoulders.stream().anyMatch(boulder -> boulder.getGrade() == grade))
            .map(grade -> {
                long topsOfGrade = triedBoulders
                    .stream()
                    .filter(boulder -> boulder.getGrade() == grade)
                    .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
                    .count();
                double percentage = 0.0;
                if (totalTops > 0) {
                    percentage = ((double) topsOfGrade / totalTops) * 100;
                }
                GradeDistributionDTO response = new GradeDistributionDTO();
                response.setGrade(grade);
                response.setPercentage(percentage);
                response.setAbsoluteTops(topsOfGrade);
                return response;
            })
            .toList();

        GradeDistributionResponseDTO response = new GradeDistributionResponseDTO();

        response.setTotalTops(totalTops);
        response.setGrades(gradeDistribution);
        return response;
    }

    /**
     * Converts a climbing grade into its numeric representation.
     *
     * @param grade the grade to convert
     * @return the numeric value assigned to the grade
     */
    private int getGradeValue(Grade grade) {
        return switch (grade) {
            case FB1 -> 1;
            case FB1_PLUS -> 2;
            case FB2 -> 3;
            case FB2_PLUS -> 4;
            case FB3 -> 5;
            case FB3_PLUS -> 6;
            case FB4 -> 7;
            case FB4_PLUS -> 8;
            case FB5 -> 9;
            case FB5_PLUS -> 10;
            case FB6 -> 11;
            case FB6_PLUS -> 12;
            case FB6_A -> 13;
            case FB6_B -> 14;
            case FB6_C -> 15;
            case FB7 -> 16;
            case FB7_PLUS -> 17;
            case FB7_A -> 18;
            case FB7_B -> 19;
            case FB7_C -> 20;
            case FB8 -> 21;
            case FB8_PLUS -> 22;
        };
    }

    /**
     * Converts a numeric grade value into the closest corresponding climbing grade.
     *
     * @param averageValue the numeric grade value to convert
     * @return the display name of the closest grade, or {@code null} if no grade is found
     */
    private String getGradeFromValue(double averageValue) {
        Grade closestGrade = null;
        double smallestDifference = Double.MAX_VALUE;

        for (Grade grade : Grade.values()) {
            double difference = Math.abs(getGradeValue(grade) - averageValue);

            if (difference < smallestDifference) {
                smallestDifference = difference;
                closestGrade = grade;
            }
        }

        return closestGrade != null ? closestGrade.getDisplayName() : null;
    }

    /**
     * Calculates progress statistics for the specified boulder attribute
     * as part of the strengths and weaknesses analysis.
     *
     * @param context the progress context containing the user's boulders and attempts
     * @param attributeType the attribute for which progress is to be calculated
     * @return a list of statistics for the values of the specified attribute
     */
    private List<AttributeStatsResponseDTO> getProgressByAttributeSW(
        ProgressContext context,
        BoulderAttribute attributeType
    ) {
        List<Boulder> boulders = context.getBoulders();

        return switch (attributeType) {
            case GRIP_TYPE -> calculateAttributeProgress(boulders, GripType.values(), Boulder::getGripType, context);
            case WALL_ANGLE -> calculateAttributeProgress(boulders, WallAngle.values(), Boulder::getWallAngle, context);
            case CLIMBING_STYLE -> calculateAttributeProgress(
                boulders,
                ClimbingStyle.values(),
                Boulder::getClimbingStyle,
                context
            );
            case ROUTE_CHARACTER -> calculateAttributeProgress(
                boulders,
                RouteCharacter.values(),
                Boulder::getRouteCharacter,
                context
            );
        };
    }

    /**
     * Calculates progress statistics grouped by a selected boulder attribute.
     *
     * <p>Supported attributes include grip type, wall angle, climbing style,
     * and route character.
     *
     * @param user the user whose progress is to be calculated
     * @param attributeType the attribute used to group the progress statistics
     * @return a list of progress statistics for the selected attribute
     */
    public List<AttributeStatsResponseDTO> getProgressByAttribute(User user, BoulderAttribute attributeType) {
        ProgressContext context = createProgressContext(user);
        List<Boulder> boulders = context.getBoulders();

        return switch (attributeType) {
            case GRIP_TYPE -> calculateAttributeProgress(boulders, GripType.values(), Boulder::getGripType, context);
            case WALL_ANGLE -> calculateAttributeProgress(boulders, WallAngle.values(), Boulder::getWallAngle, context);
            case CLIMBING_STYLE -> calculateAttributeProgress(
                boulders,
                ClimbingStyle.values(),
                Boulder::getClimbingStyle,
                context
            );
            case ROUTE_CHARACTER -> calculateAttributeProgress(
                boulders,
                RouteCharacter.values(),
                Boulder::getRouteCharacter,
                context
            );
        };
    }

    /**
     * Calculates progress statistics for each value of a specified enum attribute.
     *
     * <p>Only attribute values represented by at least one boulder are included.
     * Statistics include attempted boulders, tops, open projects, flashes, zones,
     * success and flash rates, average attempts, and grade information.
     *
     * @param boulders the boulders to evaluate
     * @param values the possible values of the selected enum attribute
     * @param attributeGetter function for retrieving the attribute value from a boulder
     * @param context the progress context containing attempt data
     * @param <T> the enum type of the attribute
     * @return a list of statistics grouped by attribute value
     */
    private <T extends Enum<T>> List<AttributeStatsResponseDTO> calculateAttributeProgress(
        List<Boulder> boulders,
        T[] values,
        Function<Boulder, T> attributeGetter,
        ProgressContext context
    ) {
        return Arrays.stream(values)
            .filter(value -> boulders.stream().anyMatch(boulder -> attributeGetter.apply(boulder) == value))
            .map(value -> {
                List<Boulder> filteredBoulders = boulders
                    .stream()
                    .filter(boulder -> attributeGetter.apply(boulder) == value)
                    .toList();

                // only consider boulders with atleast one trie
                List<Boulder> triedBoulders = filteredBoulders
                    .stream()
                    .filter(boulder -> hasBeenTried(boulder, context))
                    .toList();

                // topped boulders
                List<Boulder> toppedBoulders = filteredBoulders
                    .stream()
                    .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
                    .toList();

                // open projects: boulder has never been topped AND has atleast one trie
                List<Boulder> openProjects = filteredBoulders
                    .stream()
                    .filter(boulder -> !Boolean.TRUE.equals(boulder.getFirstAscent()))
                    .filter(boulder -> hasBeenTried(boulder, context))
                    .toList();

                // boulders that haven't been topped, but atleast one trie
                List<Boulder> zoneBoulders = filteredBoulders
                    .stream()
                    .filter(boulder -> !Boolean.TRUE.equals(boulder.getFirstAscent()))
                    .filter(boulder -> hasZone(boulder, context))
                    .toList();

                long amountOfTriedBoulders = triedBoulders.size();
                long amountOfTops = toppedBoulders.size();
                long amountOfOpenProjects = openProjects.size();
                long amountOfFlashes = filteredBoulders
                    .stream()
                    .filter(boulder -> Boolean.TRUE.equals(boulder.getFlashed()))
                    .count();

                long amountOfZones = zoneBoulders.size();
                double successRate =
                    amountOfTriedBoulders == 0 ? 0.0 : ((double) amountOfTops / amountOfTriedBoulders) * 100;
                double flashRate =
                    amountOfTriedBoulders == 0 ? 0.0 : ((double) amountOfFlashes / amountOfTriedBoulders) * 100;
                double averageAttemptsUntilTop = toppedBoulders
                    .stream()
                    .mapToLong(boulder -> calculateAttemptsUntilTop(boulder, context))
                    .average()
                    .orElse(0.0);

                double averageTriesOnOpenProjects = openProjects
                    .stream()
                    .mapToLong(boulder -> calculateTotalTriesForBoulder(boulder, context))
                    .average()
                    .orElse(0.0);

                String avgGrade = calculateAverageGrade(toppedBoulders);
                String maxGrade = calculateMaxGrade(toppedBoulders);
                String highestZoneGrade = calculateMaxGrade(zoneBoulders);
                String avgGradeOnOpenProjects = calculateAverageGrade(openProjects);
                AttributeStatsResponseDTO response = new AttributeStatsResponseDTO();

                response.setAttribute(value.name());
                response.setAmountOfTriedBoulders(amountOfTriedBoulders);
                response.setAmountOfTops(amountOfTops);
                response.setOpenProjects(amountOfOpenProjects);
                response.setAmountOfFlashes(amountOfFlashes);
                response.setAmountOfZones(amountOfZones);
                response.setSuccessRate(successRate);
                response.setFlashRate(flashRate);
                response.setAverageAttemptsUntilTop(averageAttemptsUntilTop);
                response.setAverageTriesOnOpenProjects(averageTriesOnOpenProjects);
                response.setAvgGrade(avgGrade);
                response.setMaxGrade(maxGrade);
                response.setHighestProjectZoneGrade(highestZoneGrade);
                response.setAvgGradeOnOpenProjects(avgGradeOnOpenProjects);

                return response;
            })
            .toList();
    }

    /**
     * Checks whether the user has reached a zone on a boulder.
     *
     * @param boulder the boulder to check
     * @param context the progress context containing attempt data
     * @return {@code true} if at least one attempt reached the zone, otherwise {@code false}
     */
    private boolean hasZone(Boulder boulder, ProgressContext context) {
        return context.getAttemptsByBoulder().getOrDefault(boulder, List.of()).stream().anyMatch(Attempts::isZone);
    }

    /**
     * Calculates the average grade of a list of boulders.
     *
     * @param boulders the boulders whose grades are to be averaged
     * @return the display name of the grade closest to the average,
     *         or {@code null} if the list contains no grades
     */
    private String calculateAverageGrade(List<Boulder> boulders) {
        OptionalDouble average = boulders.stream().map(Boulder::getGrade).mapToInt(this::getGradeValue).average();

        if (average.isEmpty()) {
            return null;
        }

        return getGradeFromValue(average.getAsDouble());
    }

    /**
     * Determines the highest grade among a list of boulders.
     *
     * @param boulders the boulders to evaluate
     * @return the display name of the highest grade, or {@code null} if no grade exists
     */
    private String calculateMaxGrade(List<Boulder> boulders) {
        return boulders
            .stream()
            .map(Boulder::getGrade)
            .max(Comparator.comparingInt(this::getGradeValue))
            .map(Grade::getDisplayName)
            .orElse(null);
    }

    /**
     * Calculates progress statistics for boulders matching the specified filters.
     *
     * <p>Each attribute and grade boundary is optional. When provided, only boulders
     * matching all selected criteria are included in the calculation.
     *
     * @param user the user whose progress is to be calculated
     * @param gripType the grip type filter, or {@code null} if not selected
     * @param wallAngle the wall angle filter, or {@code null} if not selected
     * @param climbingStyle the climbing style filter, or {@code null} if not selected
     * @param routeCharacter the route character filter, or {@code null} if not selected
     * @param minGrade the minimum grade, or {@code null} if no lower boundary is selected
     * @param ceilingGrade the maximum grade, or {@code null} if no upper boundary is selected
     * @return progress statistics for the matching boulders
     * @throws IllegalArgumentException if the minimum grade is higher than the maximum grade
     */
    public FilteredProgressDTO getProgressByFilters(
        User user,
        GripType gripType,
        WallAngle wallAngle,
        ClimbingStyle climbingStyle,
        RouteCharacter routeCharacter,
        Grade minGrade,
        Grade ceilingGrade
    ) {
        // assures that minGrade is indeed smaller than maxGrade
        if (minGrade != null && ceilingGrade != null && compareGrades(minGrade, ceilingGrade) > 0) {
            throw new IllegalArgumentException("Der minimale Grade darf nicht größer als der maximale Grade sein.");
        }

        ProgressContext context = createProgressContext(user);

        List<Boulder> matchingBoulders = context
            .getBoulders()
            .stream()

            // Grip type
            .filter(boulder -> gripType == null || boulder.getGripType() == gripType)

            // Wall angle
            .filter(boulder -> wallAngle == null || boulder.getWallAngle() == wallAngle)

            // Climbing style
            .filter(boulder -> climbingStyle == null || boulder.getClimbingStyle() == climbingStyle)

            // Route character
            .filter(boulder -> routeCharacter == null || boulder.getRouteCharacter() == routeCharacter)

            // lower grade-limit
            .filter(boulder -> minGrade == null || compareGrades(boulder.getGrade(), minGrade) >= 0)

            // upper grade-limit
            .filter(boulder -> ceilingGrade == null || compareGrades(boulder.getGrade(), ceilingGrade) <= 0)

            .toList();

        // Boulder with atleast one trie
        List<Boulder> triedBoulders = matchingBoulders
            .stream()
            .filter(boulder -> hasBeenTried(boulder, context))
            .toList();

        // topped boulders
        List<Boulder> toppedBoulders = matchingBoulders
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .toList();

        // open projects: atleast one trie AND no recorded tops
        List<Boulder> openProjects = matchingBoulders
            .stream()
            .filter(boulder -> !Boolean.TRUE.equals(boulder.getFirstAscent()))
            .filter(boulder -> hasBeenTried(boulder, context))
            .toList();

        // open projects with atleast one zone
        List<Boulder> zoneBoulders = matchingBoulders
            .stream()
            .filter(boulder -> !Boolean.TRUE.equals(boulder.getFirstAscent()))
            .filter(boulder -> hasZone(boulder, context))
            .toList();

        long amountOfTriedBoulders = triedBoulders.size();
        long amountOfTops = toppedBoulders.size();
        long amountOfOpenProjects = openProjects.size();
        long amountOfFlashes = matchingBoulders
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFlashed()))
            .count();

        long amountOfZones = zoneBoulders.size();
        double successRate = amountOfTriedBoulders == 0 ? 0.0 : ((double) amountOfTops / amountOfTriedBoulders) * 100;
        double flashRate = amountOfTriedBoulders == 0 ? 0.0 : ((double) amountOfFlashes / amountOfTriedBoulders) * 100;
        double averageAttemptsUntilTop = toppedBoulders
            .stream()
            .mapToLong(boulder -> calculateAttemptsUntilTop(boulder, context))
            .average()
            .orElse(0.0);

        double averageTriesOnOpenProjects = openProjects
            .stream()
            .mapToLong(boulder -> calculateTotalTriesForBoulder(boulder, context))
            .average()
            .orElse(0.0);

        // average grade of all topped boulders
        String avgGrade = calculateAverageGrade(toppedBoulders);

        // highest grade of all topped boulders
        String maxGrade = calculateMaxGrade(toppedBoulders);

        // highest grade of all zoned projects
        String highestProjectZoneGrade = calculateMaxGrade(zoneBoulders);

        // average grade of all projects
        String avgGradeOnOpenProjects = calculateAverageGrade(openProjects);

        FilteredProgressDTO response = new FilteredProgressDTO();

        response.setAmountOfTriedBoulders(amountOfTriedBoulders);
        response.setAmountOfTops(amountOfTops);
        response.setOpenProjects(amountOfOpenProjects);
        response.setAmountOfFlashes(amountOfFlashes);
        response.setAmountOfZones(amountOfZones);
        response.setSuccessRate(successRate);
        response.setFlashRate(flashRate);
        response.setAverageAttemptsUntilTop(averageAttemptsUntilTop);
        response.setAverageTriesOnOpenProjects(averageTriesOnOpenProjects);
        response.setAvgGrade(avgGrade);
        response.setMaxGrade(maxGrade);
        response.setHighestProjectZoneGrade(highestProjectZoneGrade);
        response.setAvgGradeOnOpenProjects(avgGradeOnOpenProjects);

        return response;
    }

    /**
     * Calculates the number of attempted boulders matching each possible filter option.
     *
     * <p>For each filter category, the currently selected value of that category is ignored,
     * while all other selected filters remain active. This allows the frontend to display
     * updated counts for available filter options.
     *
     * @param user the user whose boulders are to be counted
     * @param selectedGripType the currently selected grip type
     * @param selectedWallAngle the currently selected wall angle
     * @param selectedClimbingStyle the currently selected climbing style
     * @param selectedRouteCharacter the currently selected route character
     * @param minGrade the currently selected minimum grade
     * @param maxGrade the currently selected maximum grade
     * @return a response containing counts for each available filter option
     * @throws IllegalArgumentException if the minimum grade is higher than the maximum grade
     */
    public ProgressFilterCountResponseDTO getFilterOptionCounts(
        User user,
        GripType selectedGripType,
        WallAngle selectedWallAngle,
        ClimbingStyle selectedClimbingStyle,
        RouteCharacter selectedRouteCharacter,
        Grade minGrade,
        Grade maxGrade
    ) {
        if (minGrade != null && maxGrade != null && compareGrades(minGrade, maxGrade) > 0) {
            throw new IllegalArgumentException("Der minimale Grade darf nicht größer als der maximale Grade sein.");
        }

        ProgressContext context = createProgressContext(user);

        /*
         * ============================================================
         * Only TRIED BOULDERS
         * ============================================================
         *
         * Users can create Boulders, without attaching any Attempts to them.
         * Such boulders without attempts aren't being considered for this methode.
         *
         */
        List<Boulder> triedBoulders = context
            .getBoulders()
            .stream()
            .filter(boulder -> hasBeenTried(boulder, context))
            .toList();

        ProgressFilterCountResponseDTO response = new ProgressFilterCountResponseDTO();

        /*
         * ============================================================
         * GRIP TYPES
         * ============================================================
         *
         * The chosen gripType is being ignored for the calculation of the other gripTypes.
         * All other filter options are still being applied.
         */
        List<ProgressFilterCountDTO> gripTypeCounts = Arrays.stream(GripType.values())
            .map(gripType -> {
                long count = triedBoulders
                    .stream()
                    .filter(boulder -> boulder.getGripType() == gripType)
                    .filter(boulder -> selectedWallAngle == null || boulder.getWallAngle() == selectedWallAngle)
                    .filter(
                        boulder -> selectedClimbingStyle == null || boulder.getClimbingStyle() == selectedClimbingStyle
                    )
                    .filter(
                        boulder ->
                            selectedRouteCharacter == null || boulder.getRouteCharacter() == selectedRouteCharacter
                    )
                    .filter(boulder -> minGrade == null || compareGrades(boulder.getGrade(), minGrade) >= 0)
                    .filter(boulder -> maxGrade == null || compareGrades(boulder.getGrade(), maxGrade) <= 0)
                    .count();
                return new ProgressFilterCountDTO(gripType.name(), count);
            })
            .toList();

        /*
         * ============================================================
         * WALL ANGLES
         * ============================================================
         */
        List<ProgressFilterCountDTO> wallAngleCounts = Arrays.stream(WallAngle.values())
            .map(wallAngle -> {
                long count = triedBoulders
                    .stream()
                    .filter(boulder -> boulder.getWallAngle() == wallAngle)
                    .filter(boulder -> selectedGripType == null || boulder.getGripType() == selectedGripType)
                    .filter(
                        boulder -> selectedClimbingStyle == null || boulder.getClimbingStyle() == selectedClimbingStyle
                    )
                    .filter(
                        boulder ->
                            selectedRouteCharacter == null || boulder.getRouteCharacter() == selectedRouteCharacter
                    )
                    .filter(boulder -> minGrade == null || compareGrades(boulder.getGrade(), minGrade) >= 0)
                    .filter(boulder -> maxGrade == null || compareGrades(boulder.getGrade(), maxGrade) <= 0)
                    .count();
                return new ProgressFilterCountDTO(wallAngle.name(), count);
            })
            .toList();

        /*
         * ============================================================
         * CLIMBING STYLES
         * ============================================================
         */
        List<ProgressFilterCountDTO> climbingStyleCounts = Arrays.stream(ClimbingStyle.values())
            .map(climbingStyle -> {
                long count = triedBoulders
                    .stream()
                    .filter(boulder -> boulder.getClimbingStyle() == climbingStyle)
                    .filter(boulder -> selectedGripType == null || boulder.getGripType() == selectedGripType)
                    .filter(boulder -> selectedWallAngle == null || boulder.getWallAngle() == selectedWallAngle)
                    .filter(
                        boulder ->
                            selectedRouteCharacter == null || boulder.getRouteCharacter() == selectedRouteCharacter
                    )
                    .filter(boulder -> minGrade == null || compareGrades(boulder.getGrade(), minGrade) >= 0)
                    .filter(boulder -> maxGrade == null || compareGrades(boulder.getGrade(), maxGrade) <= 0)
                    .count();
                return new ProgressFilterCountDTO(climbingStyle.name(), count);
            })
            .toList();

        /*
         * ============================================================
         * ROUTE CHARACTERS
         * ============================================================
         */
        List<ProgressFilterCountDTO> routeCharacterCounts = Arrays.stream(RouteCharacter.values())
            .map(routeCharacter -> {
                long count = triedBoulders
                    .stream()
                    .filter(boulder -> boulder.getRouteCharacter() == routeCharacter)
                    .filter(boulder -> selectedGripType == null || boulder.getGripType() == selectedGripType)
                    .filter(boulder -> selectedWallAngle == null || boulder.getWallAngle() == selectedWallAngle)
                    .filter(
                        boulder -> selectedClimbingStyle == null || boulder.getClimbingStyle() == selectedClimbingStyle
                    )
                    .filter(boulder -> minGrade == null || compareGrades(boulder.getGrade(), minGrade) >= 0)
                    .filter(boulder -> maxGrade == null || compareGrades(boulder.getGrade(), maxGrade) <= 0)
                    .count();
                return new ProgressFilterCountDTO(routeCharacter.name(), count);
            })
            .toList();

        /*
         * ============================================================
         * MIN GRADES
         * ============================================================
         *
         * For every possible MinGrade:  Boulder Grade >= chosen Grade
         * A chosen maxGrade will be considered.
         *
         * Example:
         *
         * MinGrade: 6a
         * MaxGrade: 7b
         * -> only boulder routes between 6a and 7b will be counted.
         */
        List<ProgressFilterCountDTO> minGradeCounts = Arrays.stream(Grade.values())
            .map(grade -> {
                long count = triedBoulders
                    .stream()
                    .filter(boulder -> selectedGripType == null || boulder.getGripType() == selectedGripType)
                    .filter(boulder -> selectedWallAngle == null || boulder.getWallAngle() == selectedWallAngle)
                    .filter(
                        boulder -> selectedClimbingStyle == null || boulder.getClimbingStyle() == selectedClimbingStyle
                    )
                    .filter(
                        boulder ->
                            selectedRouteCharacter == null || boulder.getRouteCharacter() == selectedRouteCharacter
                    )

                    /*
                     * MinGrade-condition:
                     *
                     * The grade of the boulder has to be atleast as high as the minGrade
                     */
                    .filter(boulder -> compareGrades(boulder.getGrade(), grade) >= 0)

                    /*
                     * If a maxGrade has been chosen, it also has to be considered
                     */
                    .filter(boulder -> maxGrade == null || compareGrades(boulder.getGrade(), maxGrade) <= 0)

                    .count();

                return new ProgressFilterCountDTO(grade.getDisplayName(), count);
            })
            .toList();
        /*
         * ============================================================
         * MAX GRADES
         * ============================================================
         */
        List<ProgressFilterCountDTO> maxGradeCounts = Arrays.stream(Grade.values())
            .map(grade -> {
                long count = triedBoulders
                    .stream()
                    .filter(boulder -> selectedGripType == null || boulder.getGripType() == selectedGripType)
                    .filter(boulder -> selectedWallAngle == null || boulder.getWallAngle() == selectedWallAngle)
                    .filter(
                        boulder -> selectedClimbingStyle == null || boulder.getClimbingStyle() == selectedClimbingStyle
                    )
                    .filter(
                        boulder ->
                            selectedRouteCharacter == null || boulder.getRouteCharacter() == selectedRouteCharacter
                    )

                    /*
                     * MaxGrade-condition:
                     *
                     * boulder aren't allowed to have a higher grade, than the chosen maxGrade
                     */
                    .filter(boulder -> compareGrades(boulder.getGrade(), grade) <= 0)

                    /*
                     * if a minGrade has been chosen, it has to be considered
                     */
                    .filter(boulder -> minGrade == null || compareGrades(boulder.getGrade(), minGrade) >= 0)
                    .count();

                return new ProgressFilterCountDTO(grade.getDisplayName(), count);
            })
            .toList();

        /*
         * ============================================================
         * RESPONSE
         * ============================================================
         */
        response.setGripTypes(gripTypeCounts);
        response.setWallAngles(wallAngleCounts);
        response.setClimbingStyles(climbingStyleCounts);
        response.setRouteCharacters(routeCharacterCounts);
        response.setMinGrades(minGradeCounts);
        response.setMaxGrades(maxGradeCounts);

        return response;
    }

    /**
     * Analyzes the user's strengths and weaknesses across boulder attributes.
     *
     * <p>Each attribute value is evaluated using a composite score based on success,
     * efficiency, and project performance. Values that significantly exceed or fall below
     * the user's average score are classified as strengths or weaknesses.
     *
     * @param user the user whose strengths and weaknesses are to be analyzed
     * @return a response containing the identified strengths and weaknesses
     */
    public StrengthWeaknessResponseDTO getStrengthsAndWeaknesses(User user) {
        ProgressContext context = createProgressContext(user);
        List<StrengthWeaknessDTO> strengths = new ArrayList<>();
        List<StrengthWeaknessDTO> weaknesses = new ArrayList<>();
        double maxGradeUser = calculateMaxGradeValue(context);

        for (BoulderAttribute attributeType : BoulderAttribute.values()) {
            List<AttributeStatsResponseDTO> stats = getProgressByAttributeSW(context, attributeType);

            List<CompareAttributeDTO> compareStats = stats
                .stream()
                .map(stat -> createCompareAttributeDTO(context, stat, attributeType))
                .toList();

            compareAttributes(compareStats, attributeType, strengths, weaknesses, maxGradeUser);
        }

        StrengthWeaknessResponseDTO response = new StrengthWeaknessResponseDTO();
        response.setStrengths(strengths);
        response.setWeaknesses(weaknesses);

        return response;
    }

    /**
     * Compares the composite scores of attribute values and identifies strengths and weaknesses.
     *
     * <p>Only attribute values with at least five attempted boulders are considered.
     * A score must differ from the average by at least five points to be classified.
     *
     * @param stats the statistics of the attribute values to compare
     * @param attributeType the attribute category being evaluated
     * @param strengths the list to which identified strengths are added
     * @param weaknesses the list to which identified weaknesses are added
     * @param maxGradeUser the numeric value of the user's highest topped grade
     */
    private void compareAttributes(
        List<CompareAttributeDTO> stats,
        BoulderAttribute attributeType,
        List<StrengthWeaknessDTO> strengths,
        List<StrengthWeaknessDTO> weaknesses,
        double maxGradeUser
    ) {
        final int MINIMUM_TRIED_BOULDERS = 5;
        final double THRESHOLD = 5.0;
        List<CompareAttributeDTO> validStats = stats
            .stream()
            .filter(stat -> stat.getAmountOfTriedBoulders() >= MINIMUM_TRIED_BOULDERS)
            .toList();
        if (validStats.size() < 2) {
            return;
        }

        double averageScore = validStats
            .stream()
            .mapToDouble(stat -> calculateCompositeScore(stat, maxGradeUser))
            .average()
            .orElse(0.0);
        for (CompareAttributeDTO stat : validStats) {
            double compositeScore = calculateCompositeScore(stat, maxGradeUser);
            if (compositeScore >= averageScore + THRESHOLD) {
                strengths.add(createStrengthWeaknessDTO(stat, attributeType, compositeScore));
            } else if (compositeScore <= averageScore - THRESHOLD) {
                weaknesses.add(createStrengthWeaknessDTO(stat, attributeType, compositeScore));
            }
        }
    }

    /**
     * Creates a DTO representing an identified strength or weakness.
     *
     * @param stat the attribute statistics being evaluated
     * @param attributeType the category of the attribute
     * @param compositeScore the calculated composite score
     * @return a DTO containing the attribute category, value, and score
     */
    private StrengthWeaknessDTO createStrengthWeaknessDTO(
        CompareAttributeDTO stat,
        BoulderAttribute attributeType,
        double compositeScore
    ) {
        StrengthWeaknessDTO response = new StrengthWeaknessDTO();
        response.setAttributeType(attributeType);
        response.setAttribute(stat.getAttribute());
        response.setCompositeScore(compositeScore);
        return response;
    }

    /**
     * Calculates the composite performance score for an attribute value.
     *
     * <p>The score consists of success performance, efficiency, and project performance,
     * weighted at 55%, 40%, and 5%, respectively.
     *
     * @param stat the attribute statistics used for the calculation
     * @param maxGradeUser the numeric value of the user's highest topped grade
     * @return the weighted composite score
     */
    private double calculateCompositeScore(CompareAttributeDTO stat, double maxGradeUser) {
        double successFactor = calculateSuccessFactor(stat, maxGradeUser);
        double efficiencyFactor = calculateEfficiencyFactor(stat);
        double projectFactor = calculateProjectFactor(stat);
        return successFactor * 0.55 + efficiencyFactor * 0.40 + projectFactor * 0.05;
    }

    /**
     * Calculates the success performance factor for an attribute.
     *
     * <p>Combines the success rate weighted by the average topped grade and
     * the flash rate weighted by the average flashed grade.
     *
     * @param stat the attribute statistics used for the calculation
     * @param gradeMaxOverall the numeric value of the user's highest topped grade
     * @return the calculated success performance factor, or {@code 0.0}
     *         if the user's maximum grade is not positive
     */
    private double calculateSuccessFactor(CompareAttributeDTO stat, double gradeMaxOverall) {
        if (gradeMaxOverall <= 0) {
            return 0.0;
        }
        double gradeAverageTopForAttribute = stat.getGradeAvgTop();
        double gradeAverageFlashForAttribute = stat.getGradeAvgFlash();
        double successFactor =
            stat.getSuccessRate() * (gradeAverageTopForAttribute / gradeMaxOverall) * 0.7 +
            stat.getFlashRate() * (gradeAverageFlashForAttribute / gradeMaxOverall) * 0.3;

        return successFactor;
    }

    /**
     * Determines the numeric value of the user's highest topped grade.
     *
     * @param context the progress context containing the user's boulders
     * @return the numeric value of the highest topped grade, or {@code 0} if no tops exist
     */
    private int calculateMaxGradeValue(ProgressContext context) {
        return context
            .getBoulders()
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .map(Boulder::getGrade)
            .mapToInt(this::getGradeValue)
            .max()
            .orElse(0);
    }

    /**
     * Creates a comparison DTO containing the statistics required for the strengths
     * and weaknesses analysis.
     *
     * @param context the progress context containing the user's boulders and attempts
     * @param stat the attribute statistics to convert
     * @param attributeType the attribute category being evaluated
     * @return a DTO containing the comparison metrics for the attribute value
     */
    private CompareAttributeDTO createCompareAttributeDTO(
        ProgressContext context,
        AttributeStatsResponseDTO stat,
        BoulderAttribute attributeType
    ) {
        CompareAttributeDTO response = new CompareAttributeDTO();
        response.setAttribute(stat.getAttribute());
        response.setAmountOfTriedBoulders(stat.getAmountOfTriedBoulders());
        response.setAmountOfTops(stat.getAmountOfTops());
        response.setSuccessRate(stat.getSuccessRate());
        response.setFlashRate(stat.getFlashRate());
        response.setAverageAttemptsUntilTop(stat.getAverageAttemptsUntilTop());
        response.setAverageTriesOnOpenProjects(stat.getAverageTriesOnOpenProjects());

        response.setGradeAvgTop(calculateGradeAverageTopForAttribute(context, attributeType, stat.getAttribute()));
        response.setGradeAvgFlash(calculateGradeAverageFlashForAttribute(context, attributeType, stat.getAttribute()));

        return response;
    }

    /**
     * Calculates the average flashed grade for a specific attribute value.
     *
     * @param context the progress context containing the user's boulders
     * @param attributeType the attribute category to evaluate
     * @param attributeValue the specific attribute value to filter by
     * @return the numeric average grade of flashed boulders, or {@code 0.0} if none exist
     */
    private double calculateGradeAverageFlashForAttribute(
        ProgressContext context,
        BoulderAttribute attributeType,
        String attributeValue
    ) {
        List<Boulder> boulders = context.getTriedBoulders();

        return switch (attributeType) {
            case GRIP_TYPE -> calculateAverageFlashGradeForAttribute(boulders, attributeValue, boulder ->
                boulder.getGripType().name()
            );
            case WALL_ANGLE -> calculateAverageFlashGradeForAttribute(boulders, attributeValue, boulder ->
                boulder.getWallAngle().name()
            );
            case CLIMBING_STYLE -> calculateAverageFlashGradeForAttribute(boulders, attributeValue, boulder ->
                boulder.getClimbingStyle().name()
            );
            case ROUTE_CHARACTER -> calculateAverageFlashGradeForAttribute(boulders, attributeValue, boulder ->
                boulder.getRouteCharacter().name()
            );
        };
    }

    /**
     * Calculates the average numeric grade of flashed boulders matching an attribute value.
     *
     * @param boulders the boulders to evaluate
     * @param attributeValue the attribute value to filter by
     * @param attributeGetter function for retrieving the attribute value from a boulder
     * @return the average numeric grade of matching flashed boulders,
     *         or {@code 0.0} if no matching boulders exist
     */
    private double calculateAverageFlashGradeForAttribute(
        List<Boulder> boulders,
        String attributeValue,
        Function<Boulder, String> attributeGetter
    ) {
        return boulders
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFlashed()))
            .filter(boulder -> attributeGetter.apply(boulder).equals(attributeValue))
            .map(Boulder::getGrade)
            .mapToInt(this::getGradeValue)
            .average()
            .orElse(0.0);
    }

    /**
     * Calculates the average topped grade for a specific attribute value.
     *
     * @param context the progress context containing the user's boulders
     * @param attributeType the attribute category to evaluate
     * @param attributeValue the specific attribute value to filter by
     * @return the numeric average grade of topped boulders, or {@code 0.0} if none exist
     */
    private double calculateGradeAverageTopForAttribute(
        ProgressContext context,
        BoulderAttribute attributeType,
        String attributeValue
    ) {
        List<Boulder> boulders = context.getTriedBoulders();

        return switch (attributeType) {
            case GRIP_TYPE -> calculateAverageGradeForAttribute(boulders, attributeValue, boulder ->
                boulder.getGripType().name()
            );
            case WALL_ANGLE -> calculateAverageGradeForAttribute(boulders, attributeValue, boulder ->
                boulder.getWallAngle().name()
            );
            case CLIMBING_STYLE -> calculateAverageGradeForAttribute(boulders, attributeValue, boulder ->
                boulder.getClimbingStyle().name()
            );
            case ROUTE_CHARACTER -> calculateAverageGradeForAttribute(boulders, attributeValue, boulder ->
                boulder.getRouteCharacter().name()
            );
        };
    }

    /**
     * Calculates the average numeric grade of topped boulders matching an attribute value.
     *
     * @param boulders the boulders to evaluate
     * @param attributeValue the attribute value to filter by
     * @param attributeGetter function for retrieving the attribute value from a boulder
     * @return the average numeric grade of matching topped boulders,
     *         or {@code 0.0} if no matching boulders exist
     */
    private double calculateAverageGradeForAttribute(
        List<Boulder> boulders,
        String attributeValue,
        Function<Boulder, String> attributeGetter
    ) {
        return boulders
            .stream()
            .filter(boulder -> Boolean.TRUE.equals(boulder.getFirstAscent()))
            .filter(boulder -> attributeGetter.apply(boulder).equals(attributeValue))
            .map(Boulder::getGrade)
            .mapToInt(this::getGradeValue)
            .average()
            .orElse(0.0);
    }

    /**
     * Calculates the efficiency factor based on the average attempts required to top.
     *
     * <p>Lower average attempt counts result in higher efficiency scores.
     * The score is capped at a minimum of zero.
     *
     * @param stat the attribute statistics used for the calculation
     * @return the efficiency score, or {@code 0.0} if no positive attempt average exists
     */
    private double calculateEfficiencyFactor(CompareAttributeDTO stat) {
        double upperLimit = 50;
        if (stat.getAverageAttemptsUntilTop() <= 0) {
            return 0.0;
        }

        double efficiencyFactor = 100 * (1 - Math.log(stat.getAverageAttemptsUntilTop()) / Math.log(upperLimit));
        return Math.max(0.0, efficiencyFactor);
    }

    /**
     * Calculates the project factor based on the average tries on open projects.
     *
     * <p>The factor is capped at 100.
     *
     * @param stat the attribute statistics used for the calculation
     * @return the project factor, or {@code 0.0} if no positive project attempt average exists
     */
    private double calculateProjectFactor(CompareAttributeDTO stat) {
        double upperLimit = 50;

        if (stat.getAverageTriesOnOpenProjects() <= 0) {
            return 0.0;
        }

        double projectFactor = Math.min(100.0, (stat.getAverageTriesOnOpenProjects() / upperLimit) * 100);
        return projectFactor;
    }

    /**
     * Calculates the user's strengths and weaknesses based on attempts made before a specified date.
     *
     * <p>Attempts from sessions on the specified date and later are excluded from the analysis.
     * This method is intended for session-based insights.
     *
     * @param user the user whose strengths and weaknesses are to be analyzed
     * @param date the cutoff date; attempts on this date are excluded
     * @return a response containing strengths and weaknesses based on the filtered progress
     */
    public StrengthWeaknessResponseDTO getStrengthsAndWeaknessesBefore(User user, LocalDate date) {
        ProgressContext context = createProgressContext(user, date);

        List<StrengthWeaknessDTO> strengths = new ArrayList<>();
        List<StrengthWeaknessDTO> weaknesses = new ArrayList<>();

        double maxGradeUser = calculateMaxGradeValue(context);

        for (BoulderAttribute attributeType : BoulderAttribute.values()) {
            List<AttributeStatsResponseDTO> stats = getProgressByAttributeSW(context, attributeType);

            List<CompareAttributeDTO> compareStats = stats
                .stream()
                .map(stat -> createCompareAttributeDTO(context, stat, attributeType))
                .toList();

            compareAttributes(compareStats, attributeType, strengths, weaknesses, maxGradeUser);
        }

        StrengthWeaknessResponseDTO response = new StrengthWeaknessResponseDTO();

        response.setStrengths(strengths);
        response.setWeaknesses(weaknesses);

        return response;
    }

    /**
     * Internal context containing the boulders and attempts required for progress calculations.
     *
     * <p>Stores all user boulders, the subset that has been attempted, and attempts grouped
     * by their corresponding boulder to avoid repeatedly retrieving and grouping this data.
     */
    private static class ProgressContext {

        private final List<Boulder> boulders;
        private final List<Boulder> triedBoulders;
        private final Map<Boulder, List<Attempts>> attemptsByBoulder;

        /**
         * Creates a progress context using the supplied boulder and attempt data.
         *
         * @param boulders all boulders belonging to the user
         * @param triedBoulders boulders with at least one recorded attempt
         * @param attemptsByBoulder attempts grouped by their corresponding boulder
         */
        public ProgressContext(
            List<Boulder> boulders,
            List<Boulder> triedBoulders,
            Map<Boulder, List<Attempts>> attemptsByBoulder
        ) {
            this.boulders = boulders;
            this.triedBoulders = triedBoulders;
            this.attemptsByBoulder = attemptsByBoulder;
        }

        /**
         * Returns all boulders belonging to the user.
         *
         * @return the list of boulders
         */
        public List<Boulder> getBoulders() {
            return boulders;
        }

        /**
         * Returns the boulders with at least one recorded attempt.
         *
         * @return the list of attempted boulders
         */
        public List<Boulder> getTriedBoulders() {
            return triedBoulders;
        }

        /**
         * Returns the attempts grouped by boulder.
         *
         * @return a map associating each boulder with its attempts
         */
        public Map<Boulder, List<Attempts>> getAttemptsByBoulder() {
            return attemptsByBoulder;
        }
    }

    /**
     * Creates a progress context containing all boulders and attempts for a user.
     *
     * <p>Attempts are grouped by boulder, and boulders with at least one recorded try
     * are identified for use in progress calculations.
     *
     * @param user the user whose progress data is to be loaded
     * @return a progress context containing the user's boulders and attempt data
     */
    private ProgressContext createProgressContext(User user) {
        List<Boulder> boulders = boulderRepository.findByUser(user);

        List<Attempts> attempts = attemptsRepository.findByBoulderIn(boulders);

        Map<Boulder, List<Attempts>> attemptsByBoulder = attempts
            .stream()
            .collect(Collectors.groupingBy(Attempts::getBoulder));

        List<Boulder> triedBoulders = boulders
            .stream()
            .filter(boulder ->
                attemptsByBoulder
                    .getOrDefault(boulder, List.of())
                    .stream()
                    .anyMatch(attempt -> attempt.getTries() >= 1)
            )
            .toList();

        return new ProgressContext(boulders, triedBoulders, attemptsByBoulder);
    }

    /**
     * Creates a progress context containing attempts recorded before a specified date.
     *
     * <p>Only attempts belonging to sessions with a non-null date earlier than the cutoff
     * are included. The user's boulders themselves are not restricted by the cutoff date.
     *
     * @param user the user whose progress data is to be loaded
     * @param beforeDate the cutoff date; attempts on this date or later are excluded
     * @return a progress context containing the filtered attempt data
     */
    private ProgressContext createProgressContext(User user, LocalDate beforeDate) {
        List<Boulder> boulders = boulderRepository.findByUser(user);

        List<Attempts> attempts = attemptsRepository
            .findByBoulderIn(boulders)
            .stream()
            .filter(
                attempt ->
                    attempt.getSession() != null &&
                    attempt.getSession().getDate() != null &&
                    attempt.getSession().getDate().isBefore(beforeDate)
            )
            .toList();

        Map<Boulder, List<Attempts>> attemptsByBoulder = attempts
            .stream()
            .collect(Collectors.groupingBy(Attempts::getBoulder));

        List<Boulder> triedBoulders = boulders
            .stream()
            .filter(boulder ->
                attemptsByBoulder
                    .getOrDefault(boulder, List.of())
                    .stream()
                    .anyMatch(attempt -> attempt.getTries() >= 1)
            )
            .toList();

        return new ProgressContext(boulders, triedBoulders, attemptsByBoulder);
    }

    /**
     * Checks whether a boulder has at least one recorded attempt with one or more tries.
     *
     * @param boulder the boulder to check
     * @param context the progress context containing attempt data
     * @return {@code true} if the boulder has been attempted, otherwise {@code false}
     */
    private boolean hasBeenTried(Boulder boulder, ProgressContext context) {
        return context
            .getAttemptsByBoulder()
            .getOrDefault(boulder, List.of())
            .stream()
            .anyMatch(attempt -> attempt.getTries() >= 1);
    }
}
