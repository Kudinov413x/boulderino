package boulderino.boulderino.service;

import boulderino.boulderino.dto.BoulderAttributeInsightDTO;
import boulderino.boulderino.dto.BoulderInsightDTO;
import boulderino.boulderino.dto.FormerWeaknessTopDTO;
import boulderino.boulderino.dto.GradeDistributionInsightDTO;
import boulderino.boulderino.dto.HighlightResponseDTO;
import boulderino.boulderino.dto.NewHighlightDTO;
import boulderino.boulderino.dto.SessionAttemptInsightDTO;
import boulderino.boulderino.dto.SessionInsightsResponseDTO;
import boulderino.boulderino.dto.SessionPerformanceInsightDTO;
import boulderino.boulderino.dto.SessionStatsDTO;
import boulderino.boulderino.dto.StrengthWeaknessDTO;
import boulderino.boulderino.dto.StrengthWeaknessResponseDTO;
import boulderino.boulderino.entity.Attempts;
import boulderino.boulderino.entity.Boulder;
import boulderino.boulderino.entity.BoulderAttribute;
import boulderino.boulderino.entity.Grade;
import boulderino.boulderino.entity.HighlightType;
import boulderino.boulderino.entity.Session;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.AttemptsRepository;
import boulderino.boulderino.repository.SessionRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Generates detailed insights for individual climbing sessions.
 * Combines performance comparisons, boulder attributes, grade distributions,
 * highlights, and progress-related information.
 */
@Service
public class SessionStatInsightService {

    private final SessionRepository sessionRepository;
    private final AttemptsRepository attemptsRepository;
    private final StatsService statsService;
    private final HighlightsService highlightsService;
    private final ProgressService progressService;

    private static final double ATTRIBUTE_THRESHOLD = 60.0;
    private static final int MIN_BOULDERS_FOR_ATTRIBUTE_INSIGHT = 3;

    /**
     * Creates the service with the repositories and services required to generate session insights.
     *
     * @param sessionRepository repository for retrieving sessions
     * @param attemptsRepository repository for retrieving climbing attempts
     * @param statsService service for calculating session statistics
     * @param highlightsService service for retrieving climbing highlights
     * @param progressService service for retrieving historical strengths and weaknesses
     */
    public SessionStatInsightService(
        SessionRepository sessionRepository,
        AttemptsRepository attemptsRepository,
        StatsService statsService,
        HighlightsService highlightsService,
        ProgressService progressService
    ) {
        this.sessionRepository = sessionRepository;
        this.attemptsRepository = attemptsRepository;
        this.statsService = statsService;
        this.highlightsService = highlightsService;
        this.progressService = progressService;
    }

    /**
     * Collects and combines all available insights for a climbing session.
     *
     * @param session the session to analyze
     * @param user the user who owns the session
     * @return a DTO containing the session's complete insight overview
     */
    public SessionInsightsResponseDTO getSessionInsights(Session session, User user) {
        SessionInsightsResponseDTO response = new SessionInsightsResponseDTO();
        response.setSessionId(session.getId());

        // Effiziente Sends
        response.setMostEfficientSend(getMostEfficientSend(session).map(this::toAttemptInsightDTO).orElse(null));

        response.setEfficientSends(getEfficientSends(session).stream().map(this::toAttemptInsightDTO).toList());

        // Schwierigstes offenes Projekt
        response.setMostDifficultProject(getMostDifficultProject(session).map(this::toAttemptInsightDTO).orElse(null));

        // Routen im hohen Gradbereich
        response.setHighGradeRoutes(getHighGradeRoutes(session, user).stream().map(this::toAttemptInsightDTO).toList());

        // Performance-Vergleich
        response.setPerformanceInsights(getPerformanceInsights(session, user));

        // Attribute bei offenen Projekten
        response.setUntoppedAttributeInsights(getUntoppedAttributeInsights(session));

        // Gradverteilung
        response.setGradeDistributionInsights(getGradeDistributionInsights(session));

        // Neue Highlights
        response.setNewHighlights(getNewHighlightInsights(session, user));

        // Tops auf früheren Schwächen
        response.setFormerWeaknessTops(getTopsWithFormerWeaknesses(session, user));

        return response;
    }

    /**
     * Finds the most efficient successful attempt in a session.
     * Attempts with fewer tries are preferred; in case of a tie, the higher grade is preferred.
     *
     * @param session the session to analyze
     * @return an optional containing the most efficient successful attempt, if one exists
     */
    public Optional<Attempts> getMostEfficientSend(Session session) {
        List<Attempts> attempts = attemptsRepository.findBySession(session);

        return attempts
            .stream()
            .filter(Attempts::isDone)
            .filter(attempt -> attempt.getBoulder() != null)
            .min(
                Comparator.comparingInt(Attempts::getTries).thenComparing((a1, a2) ->
                    Integer.compare(
                        this.getGradeValue(a2.getBoulder().getGrade()),
                        this.getGradeValue(a1.getBoulder().getGrade())
                    )
                )
            );
    }

    /**
     * Retrieves all successful attempts completed in three tries or fewer.
     * Results are ordered by the number of tries and then by descending grade.
     *
     * @param session the session to analyze
     * @return a sorted list of efficient successful attempts
     */
    public List<Attempts> getEfficientSends(Session session) {
        List<Attempts> attempts = attemptsRepository.findBySession(session);

        return attempts
            .stream()
            .filter(Attempts::isDone)
            .filter(attempt -> attempt.getTries() <= 3)
            .filter(attempt -> attempt.getBoulder() != null)
            .sorted(
                Comparator.comparingInt(Attempts::getTries).thenComparing((a1, a2) ->
                    Integer.compare(
                        this.getGradeValue(a2.getBoulder().getGrade()),
                        this.getGradeValue(a1.getBoulder().getGrade())
                    )
                )
            )
            .toList();
    }

    /**
     * Finds the most difficult unfinished project in a session based on the number of tries.
     * If multiple projects have the same number of tries, the higher grade is preferred.
     *
     * @param session the session to analyze
     * @return an optional containing the most difficult unfinished project, if one exists
     */
    public Optional<Attempts> getMostDifficultProject(Session session) {
        List<Attempts> attempts = attemptsRepository.findBySession(session);

        return attempts
            .stream()
            .filter(attempt -> !attempt.isDone())
            .filter(attempt -> attempt.getTries() > 0)
            .filter(attempt -> attempt.getBoulder() != null)
            .filter(attempt -> attempt.getBoulder().getGrade() != null)
            .sorted(
                Comparator.comparingInt(Attempts::getTries)
                    .reversed()
                    .thenComparing((a1, a2) ->
                        Integer.compare(
                            this.getGradeValue(a2.getBoulder().getGrade()),
                            this.getGradeValue(a1.getBoulder().getGrade())
                        )
                    )
            )
            .findFirst();
    }

    /**
     * Retrieves routes from the session that are within two grade levels of the user's
     * highest successfully completed grade.
     *
     * @param session the session whose routes should be evaluated
     * @param user the user whose personal maximum grade is used
     * @return a list of qualifying attempts, or an empty list if the user has no successful tops
     */
    public List<Attempts> getHighGradeRoutes(Session session, User user) {
        // Alle bisherigen Attempts des Users laden
        List<Attempts> userAttempts = attemptsRepository.findBySessionUser(user);

        // Höchsten jemals getoppten Grad ermitteln
        Optional<Grade> maxGrade = userAttempts
            .stream()
            .filter(Attempts::isDone)
            .filter(attempt -> attempt.getBoulder() != null)
            .filter(attempt -> attempt.getBoulder().getGrade() != null)
            .map(attempt -> attempt.getBoulder().getGrade())
            .max(Comparator.comparingInt(this::getGradeValue));

        // if the User doesn't have any Tops, he also doesn't have a maxGrade
        if (maxGrade.isEmpty()) {
            return List.of();
        }

        int maxGradeValue = this.getGradeValue(maxGrade.get());
        int minGradeValue = maxGradeValue - 2;

        // only consider attempts of this Session
        List<Attempts> sessionAttempts = attemptsRepository.findBySession(session);

        return sessionAttempts
            .stream()
            .filter(attempt -> attempt.getTries() > 0)
            .filter(attempt -> attempt.getBoulder() != null)
            .filter(attempt -> attempt.getBoulder().getGrade() != null)
            .filter(attempt -> this.getGradeValue(attempt.getBoulder().getGrade()) >= minGradeValue)
            .sorted(
                Comparator.comparingInt((Attempts attempt) ->
                    this.getGradeValue(attempt.getBoulder().getGrade())
                ).reversed()
            )
            .toList();
    }

    /**
     * Compares the current session's performance metrics with the medians of up to ten
     * previous non-empty sessions. Insights are only generated when at least three
     * historical sessions are available.
     *
     * @param session the current session to evaluate
     * @param user the user whose session history is used for comparison
     * @return a list of performance insights showing metrics above their historical medians
     */
    public List<SessionPerformanceInsightDTO> getPerformanceInsights(Session session, User user) {
        // performance metrics of this session
        SessionStatsDTO current = statsService.getSessionStats(session.getId(), user);

        // No Insights for sessions without attempts
        if (current.getSessionBoulders() == 0) {
            return List.of();
        }

        // loads the metrics of historic sessions
        List<Session> previousSessions = sessionRepository.findByUserOrderByDateDescIdDesc(user);

        List<SessionStatsDTO> historicalMetrics = new ArrayList<>();

        // only the last 10 non empty sessions are being considered
        for (Session previousSession : previousSessions) {
            // skips the current session
            if (Objects.equals(previousSession.getId(), session.getId())) {
                continue;
            }

            SessionStatsDTO metrics = statsService.getSessionStats(previousSession.getId(), user);

            // skips empty sessions
            if (metrics.getSessionBoulders() == 0) {
                continue;
            }

            historicalMetrics.add(metrics);
            if (historicalMetrics.size() >= 10) {
                break;
            }
        }

        // Atleast three historic sessions are necessary for a comparison
        if (historicalMetrics.size() < 3) {
            return List.of();
        }

        // caluclates the median for every metric
        double medianSuccessRate = calculateMedian(
            historicalMetrics
                .stream()
                .map(m -> m.getSuccessRate())
                .toList()
        );

        double medianTries = calculateMedian(
            historicalMetrics
                .stream()
                .map(m -> (double) m.getSessionTries())
                .toList()
        );

        double medianTops = calculateMedian(
            historicalMetrics
                .stream()
                .map(m -> (double) m.getSessionTops())
                .toList()
        );

        double medianFlashes = calculateMedian(
            historicalMetrics
                .stream()
                .map(m -> (double) m.getSessionFlashes())
                .toList()
        );

        double medianFlashRate = calculateMedian(
            historicalMetrics
                .stream()
                .map(m -> m.getFlashRate())
                .toList()
        );

        double medianBoulders = calculateMedian(
            historicalMetrics
                .stream()
                .map(m -> (double) m.getSessionBoulders())
                .toList()
        );

        // creates insights
        List<SessionPerformanceInsightDTO> insights = new ArrayList<>();

        addInsightIfImproved(insights, "SUCCESS_RATE", current.getSuccessRate(), medianSuccessRate);

        addInsightIfImproved(insights, "TRIES", current.getSessionTries(), medianTries);

        addInsightIfImproved(insights, "TOPS", current.getSessionTops(), medianTops);

        addInsightIfImproved(insights, "FLASHES", current.getSessionFlashes(), medianFlashes);

        addInsightIfImproved(insights, "FLASHRATE", current.getFlashRate(), medianFlashRate);

        addInsightIfImproved(insights, "DIFFERENT_BOULDERS", current.getSessionBoulders(), medianBoulders);

        return insights;
    }

    /**
     * Calculates the median of a list of numeric values.
     * Returns zero if the list is empty.
     *
     * @param values the values to evaluate
     * @return the median value
     */
    private double calculateMedian(List<Double> values) {
        if (values.isEmpty()) {
            return 0.0;
        }

        List<Double> sortedValues = values.stream().sorted().toList();

        int size = sortedValues.size();
        int middle = size / 2;

        if (size % 2 == 0) {
            return (sortedValues.get(middle - 1) + sortedValues.get(middle)) / 2.0;
        }

        return sortedValues.get(middle);
    }

    /**
     * Adds a performance insight when the current metric exceeds its historical median.
     * The improvement is calculated as the absolute difference between the two values.
     *
     * @param insights the list to which the insight may be added
     * @param metric the identifier of the metric being evaluated
     * @param currentValue the current session's metric value
     * @param medianValue the historical median for the metric
     */
    private void addInsightIfImproved(
        List<SessionPerformanceInsightDTO> insights,
        String metric,
        double currentValue,
        double medianValue
    ) {
        if (currentValue <= medianValue) {
            return;
        }

        double improvement = currentValue - medianValue;

        insights.add(new SessionPerformanceInsightDTO(metric, currentValue, medianValue, improvement));
    }

    /**
     * Analyzes unfinished boulders in a session to identify frequently occurring attribute values.
     * An insight is generated when an attribute value appears in at least the configured
     * percentage of eligible boulders and the minimum sample size is met.
     *
     * @param session the session whose unfinished boulders should be analyzed
     * @return a list of attribute insights sorted by descending percentage
     */
    public List<BoulderAttributeInsightDTO> getUntoppedAttributeInsights(Session session) {
        List<Attempts> attempts = attemptsRepository.findBySession(session);

        // projects need to have atleast one trie and aren't allowed to have been topped
        List<Boulder> untoppedBoulders = attempts
            .stream()
            .filter(attempt -> attempt.getTries() >= 1)
            .filter(attempt -> !attempt.isDone())
            .map(Attempts::getBoulder)
            .filter(boulder -> boulder != null)
            .collect(
                Collectors.collectingAndThen(
                    Collectors.toMap(Boulder::getId, Function.identity(), (first, second) -> first),
                    map -> new ArrayList<>(map.values())
                )
            );

        if (untoppedBoulders.isEmpty()) {
            return List.of();
        }

        Map<BoulderAttribute, Map<String, Long>> attributeCounts = new EnumMap<>(BoulderAttribute.class);
        Map<BoulderAttribute, Long> attributeTotals = new EnumMap<>(BoulderAttribute.class);
        analyzeAttribute(
            BoulderAttribute.GRIP_TYPE,
            untoppedBoulders,
            b -> b.getGripType() != null ? b.getGripType().name() : null,
            attributeCounts,
            attributeTotals
        );

        analyzeAttribute(
            BoulderAttribute.WALL_ANGLE,
            untoppedBoulders,
            b -> b.getWallAngle() != null ? b.getWallAngle().name() : null,
            attributeCounts,
            attributeTotals
        );

        analyzeAttribute(
            BoulderAttribute.CLIMBING_STYLE,
            untoppedBoulders,
            b -> b.getClimbingStyle() != null ? b.getClimbingStyle().name() : null,
            attributeCounts,
            attributeTotals
        );
        analyzeAttribute(
            BoulderAttribute.ROUTE_CHARACTER,
            untoppedBoulders,
            b -> b.getRouteCharacter() != null ? b.getRouteCharacter().name() : null,
            attributeCounts,
            attributeTotals
        );

        List<BoulderAttributeInsightDTO> insights = new ArrayList<>();

        for (BoulderAttribute attribute : BoulderAttribute.values()) {
            long total = attributeTotals.getOrDefault(attribute, 0L);

            // the number of boulders with a certain attribute has to be higher than the threshold
            if (total < MIN_BOULDERS_FOR_ATTRIBUTE_INSIGHT) {
                continue;
            }

            Map<String, Long> counts = attributeCounts.getOrDefault(attribute, Map.of());

            for (Map.Entry<String, Long> entry : counts.entrySet()) {
                long count = entry.getValue();

                double percentage = ((double) count / total) * 100;

                if (percentage < ATTRIBUTE_THRESHOLD) {
                    continue;
                }

                BoulderAttributeInsightDTO insight = new BoulderAttributeInsightDTO();

                insight.setAttribute(attribute);
                insight.setValue(entry.getKey());
                insight.setMatchingBoulders(count);
                insight.setTotalBoulders(total);
                insight.setPercentage(percentage);

                insights.add(insight);
            }
        }

        // strongest similarity first
        return insights
            .stream()
            .sorted(Comparator.comparingDouble(BoulderAttributeInsightDTO::getPercentage).reversed())
            .toList();
    }

    /**
     * Counts the occurrences of a specific attribute value across a list of boulders.
     * Boulders without a value for the selected attribute are excluded.
     *
     * @param attribute the attribute being analyzed
     * @param boulders the boulders to evaluate
     * @param valueExtractor function that extracts the attribute value from a boulder
     * @param attributeCounts map storing the occurrence counts for each attribute value
     * @param attributeTotals map storing the number of boulders with a non-null value per attribute
     */
    private void analyzeAttribute(
        BoulderAttribute attribute,
        List<Boulder> boulders,
        Function<Boulder, String> valueExtractor,
        Map<BoulderAttribute, Map<String, Long>> attributeCounts,
        Map<BoulderAttribute, Long> attributeTotals
    ) {
        Map<String, Long> counts = new java.util.HashMap<>();

        long total = 0;

        for (Boulder boulder : boulders) {
            String value = valueExtractor.apply(boulder);
            if (value == null) {
                continue;
            }

            counts.merge(value, 1L, Long::sum);
            total++;
        }

        attributeCounts.put(attribute, counts);
        attributeTotals.put(attribute, total);
    }

    /**
     * Analyzes the grade distribution of a session and identifies the grades
     * with the most successful tops and the highest number of tries.
     *
     * @param session the session whose grade distribution should be analyzed
     * @return a list of insights describing the most frequent top and attempt grades
     */
    public List<GradeDistributionInsightDTO> getGradeDistributionInsights(Session session) {
        List<Attempts> attempts = attemptsRepository.findBySession(session);

        // Tops and tries for every Grade
        Map<Grade, Long> topsByGrade = new EnumMap<>(Grade.class);
        Map<Grade, Long> triesByGrade = new EnumMap<>(Grade.class);

        // Boulder-IDs prevent counting tops twice
        Set<Long> countedTops = new HashSet<>();

        for (Attempts attempt : attempts) {
            if (attempt.getTries() < 1 || attempt.getBoulder() == null) {
                continue;
            }

            Boulder boulder = attempt.getBoulder();
            Grade grade = boulder.getGrade();

            if (grade == null) {
                continue;
            }

            // Overall Tries on each grade
            triesByGrade.merge(grade, (long) attempt.getTries(), Long::sum);

            // Number of Tops on each grade
            if (attempt.isDone() && countedTops.add(boulder.getId())) {
                topsByGrade.merge(grade, 1L, Long::sum);
            }
        }

        // calculates overall values
        long totalTops = topsByGrade.values().stream().mapToLong(Long::longValue).sum();

        long totalTries = triesByGrade.values().stream().mapToLong(Long::longValue).sum();

        List<GradeDistributionInsightDTO> insights = new ArrayList<>();

        // Grade with the most Tops
        if (!topsByGrade.isEmpty()) {
            Map.Entry<Grade, Long> mostTops = topsByGrade
                .entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .orElseThrow();

            GradeDistributionInsightDTO insight = new GradeDistributionInsightDTO();

            insight.setType("MOST_TOPS");
            insight.setGrade(mostTops.getKey());
            insight.setValue(mostTops.getValue());
            insight.setPercentage(((double) mostTops.getValue() / totalTops) * 100);

            insights.add(insight);
        }

        // Grade with the most Tries
        if (!triesByGrade.isEmpty()) {
            Map.Entry<Grade, Long> mostTries = triesByGrade
                .entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .orElseThrow();

            GradeDistributionInsightDTO insight = new GradeDistributionInsightDTO();

            insight.setType("MOST_ATTEMPTS");
            insight.setGrade(mostTries.getKey());
            insight.setValue(mostTries.getValue());
            insight.setPercentage(((double) mostTries.getValue() / totalTries) * 100);

            insights.add(insight);
        }

        return insights;
    }

    /**
     * Retrieves highlights created during the specified session and converts them
     * into insight DTOs. Associated attempts are included when an attempt ID is available.
     *
     * @param session the session whose newly created highlights should be retrieved
     * @param user the user who owns the session
     * @return a list of insights describing the new highlights
     */
    public List<NewHighlightDTO> getNewHighlightInsights(Session session, User user) {
        List<HighlightResponseDTO> highlights = highlightsService.getHighlightsCreatedBySession(session, user);

        return highlights
            .stream()
            .map(highlight -> {
                NewHighlightDTO dto = new NewHighlightDTO();

                dto.setType(highlight.getType());
                dto.setMessage("Neues Highlight entstanden: " + highlight.getType().getDisplayName());

                if (highlight.getAttemptId() != null) {
                    dto.setSessionAttemptInsightDTO(
                        toAttemptInsightDTO(attemptsRepository.getReferenceById(highlight.getAttemptId()))
                    );
                }
                return dto;
            })
            .toList();
    }

    /**
     * Finds successful attempts in the session that match attributes previously identified
     * as weaknesses for the user.
     *
     * @param session the session to analyze
     * @param user the user whose historical weaknesses should be checked
     * @return a list of successful boulders associated with former weaknesses
     */
    public List<FormerWeaknessTopDTO> getTopsWithFormerWeaknesses(Session session, User user) {
        StrengthWeaknessResponseDTO progress = progressService.getStrengthsAndWeaknessesBefore(user, session.getDate());

        List<StrengthWeaknessDTO> weaknesses = progress.getWeaknesses();

        if (weaknesses == null || weaknesses.isEmpty()) {
            return List.of();
        }

        List<Attempts> tops = attemptsRepository
            .findBySession(session)
            .stream()
            .filter(Attempts::isDone)
            .filter(attempt -> attempt.getBoulder() != null)
            .toList();

        List<FormerWeaknessTopDTO> result = new ArrayList<>();

        for (Attempts attempt : tops) {
            Boulder boulder = attempt.getBoulder();

            List<BoulderAttributeInsightDTO> matchingWeaknesses = new ArrayList<>();

            collectFormerWeakness(matchingWeaknesses, weaknesses, boulder.getGripType(), BoulderAttribute.GRIP_TYPE);

            collectFormerWeakness(matchingWeaknesses, weaknesses, boulder.getWallAngle(), BoulderAttribute.WALL_ANGLE);

            collectFormerWeakness(
                matchingWeaknesses,
                weaknesses,
                boulder.getClimbingStyle(),
                BoulderAttribute.CLIMBING_STYLE
            );

            collectFormerWeakness(
                matchingWeaknesses,
                weaknesses,
                boulder.getRouteCharacter(),
                BoulderAttribute.ROUTE_CHARACTER
            );

            // only boulders, that atleast have one historic weakness
            if (!matchingWeaknesses.isEmpty()) {
                FormerWeaknessTopDTO dto = new FormerWeaknessTopDTO();

                dto.setBoulder(toBoulderInsightDTO(boulder));
                dto.setTries(attempt.getTries());
                dto.setFormerWeaknesses(matchingWeaknesses);
                dto.setGrade(attempt.getBoulder().getGrade());

                result.add(dto);
            }
        }

        return result;
    }

    /**
     * Checks whether a boulder's attribute value matches one of the user's previously
     * identified weaknesses. A matching weakness is added to the result list.
     *
     * @param result the list to which matching weakness insights are added
     * @param weaknesses the user's previously identified weaknesses
     * @param attributeValue the boulder's attribute value to check
     * @param attributeType the type of attribute being checked
     * @param <T> the enum type representing the attribute value
     */
    private <T extends Enum<T>> void collectFormerWeakness(
        List<BoulderAttributeInsightDTO> result,
        List<StrengthWeaknessDTO> weaknesses,
        T attributeValue,
        BoulderAttribute attributeType
    ) {
        if (attributeValue == null) {
            return;
        }

        boolean wasWeakness = weaknesses
            .stream()
            .anyMatch(
                weakness ->
                    weakness.getAttributeType() == attributeType &&
                    weakness.getAttribute().equals(attributeValue.name())
            );

        if (wasWeakness) {
            BoulderAttributeInsightDTO dto = new BoulderAttributeInsightDTO();

            dto.setAttribute(attributeType);
            dto.setValue(attributeValue.name());

            result.add(dto);
        }
    }

    /**
     * Converts a climbing grade into a numeric value to allow comparisons and sorting.
     *
     * @param grade the grade to convert
     * @return the numeric representation of the grade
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
     * Converts an attempt and its associated boulder into a session attempt insight DTO.
     *
     * @param attempt the attempt to convert
     * @return the mapped DTO, or null if the attempt or its boulder is null
     */
    private SessionAttemptInsightDTO toAttemptInsightDTO(Attempts attempt) {
        if (attempt == null || attempt.getBoulder() == null) {
            return null;
        }

        Boulder boulder = attempt.getBoulder();

        BoulderInsightDTO boulderDTO = new BoulderInsightDTO();

        boulderDTO.setId(boulder.getId());
        boulderDTO.setName(boulder.getName());

        boulderDTO.setGripType(boulder.getGripType());
        boulderDTO.setWallAngle(boulder.getWallAngle());
        boulderDTO.setClimbingStyle(boulder.getClimbingStyle());
        boulderDTO.setRouteCharacter(boulder.getRouteCharacter());

        SessionAttemptInsightDTO dto = new SessionAttemptInsightDTO();

        dto.setBoulder(boulderDTO);
        dto.setTries(attempt.getTries());
        dto.setDone(attempt.isDone());
        dto.setGrade(boulder.getGrade());

        return dto;
    }

    /**
     * Converts a boulder entity into a boulder insight DTO.
     *
     * @param boulder the boulder to convert
     * @return the mapped DTO, or null if the boulder is null
     */
    private BoulderInsightDTO toBoulderInsightDTO(Boulder boulder) {
        if (boulder == null) {
            return null;
        }

        BoulderInsightDTO dto = new BoulderInsightDTO();
        dto.setId(boulder.getId());
        dto.setName(boulder.getName());
        dto.setGripType(boulder.getGripType());
        dto.setWallAngle(boulder.getWallAngle());
        dto.setClimbingStyle(boulder.getClimbingStyle());
        dto.setRouteCharacter(boulder.getRouteCharacter());

        return dto;
    }
}
