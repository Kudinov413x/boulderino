package boulderino.boulderino.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Represents a unique boulder route created and tracked by a user.
 *
 * <p>Stores the characteristics of a boulder, including its grade,
 * wall angle, grip type, route character, and climbing style.
 * Also tracks the user's progress and achievements on the route,
 * such as first ascent and successful flash attempts.</p>
 *
 * <p>Each boulder is associated with a user and can contain
 * multiple attempts.</p>
 */
@Getter
@Setter
@Entity
public class Boulder {

    /** Unique identifier of the boulder. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Name assigned to the boulder route. */
    private String name;

    /** Difficulty grade of the boulder. */
    @Enumerated(EnumType.STRING)
    private Grade grade;

    /** User who created and tracks this boulder. */
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * Attempt records associated with this boulder.
     *
     * <p>Attempt records are removed when the boulder is deleted.
     * The relationship is excluded from JSON serialization to
     * prevent circular references.</p>
     */
    @OneToMany(mappedBy = "boulder", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Attempts> attempts = new ArrayList<>();

    /** Angle of the wall on which the boulder is located. */
    @Enumerated(EnumType.STRING)
    private WallAngle wallAngle;

    //TODO: Most Routes use mutlitple type of grips. A better long term Solution would be the Useage of a HashSet or ElementCollection.
    /** Primary type of grip required to climb the boulder. */
    @Enumerated(EnumType.STRING)
    private GripType gripType;

    /** Characteristic or defining style of the route, that the setter intended: Neutral/Blanace/Physical/Technical. */
    @Enumerated(EnumType.STRING)
    private RouteCharacter routeCharacter;

    /** Climbing style associated with the boulder: Neutral/Satic/Dynamic */
    @Enumerated(EnumType.STRING)
    private ClimbingStyle climbingStyle;

    /** Indicates whether the user already topped the route. */
    private Boolean firstAscent = false;

    /** Date on which the route was topped for the first time. */
    private LocalDate firstAscentDate;

    /** Indicates whether the boulder was completed on the first attempt (flash). */
    private Boolean flashed = false;

    public Boulder() {}
}
