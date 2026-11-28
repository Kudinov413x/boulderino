package boulderino.boulderino.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/**
 * Represents a continuous bouldering attempt of a user
 * on a specific boulder within a training session.
 *
 * <p>Tracks the number of tries, completion status, and whether
 * the user reached the zone hold. Used to record training volume
 * and individual bouldering performance.</p>
 */
@Getter
@Setter
@Entity
public class Attempts {

    /** Unique identifier of the attempt. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Number of goes made on the associated boulder. */
    private int tries;

    /** Indicates whether the boulder was successfully topped. */
    private boolean done;

    /** Indicates whether the zone hold was reached. */
    private boolean zone;

    /** Training session in which the attempts took place. */
    @ManyToOne
    private Session session;

    /** Boulder on which the attempts were made. */
    @ManyToOne
    private Boulder boulder;

    /**
     * Timestamp indicating when the attempt record was created.
     */
    @CreationTimestamp
    @Column(updatable = false) // Prevents modification after creation || Could be changed to consider editing of an Attempt
    private LocalDateTime createdAt;

    public Attempts() {}
}
