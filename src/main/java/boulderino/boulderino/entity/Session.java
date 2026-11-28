package boulderino.boulderino.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Represents a bouldering training session created by a user.
 *
 * <p>Stores general information about a training session,
 * including its name, date, location, and optional notes.
 * Each session can contain multiple boulder attempt records
 * used to track the user's climbing activities and performance.</p>
 */
@Getter
@Setter
@Entity
public class Session {

    /** Unique identifier of the training session. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Name assigned to the training session. */
    private String name;

    /** Date on which the training session took place. */
    private LocalDate date;

    /** Location where the training session took place. */
    private String location;

    /**
     * Optional notes about the training session.
     *
     * <p>Stored as a TEXT column to support longer descriptions.</p>
     */
    @Column(columnDefinition = "TEXT")
    private String notes;

    /**
     * Attempt records associated with this training session.
     *
     * <p>Attempt records are automatically removed when the
     * session is deleted. The relationship is excluded from
     * JSON serialization to prevent circular references.</p>
     */
    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Attempts> attempts = new ArrayList<>();

    /** User who created and owns this training session. */
    @ManyToOne
    private User user;
}
