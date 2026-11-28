package boulderino.boulderino.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Represents a registered user of the Boulderino application.
 *
 * <p>Stores the user's account information and manages
 * their associated training sessions and individually
 * tracked boulder routes.</p>
 */
@Getter
@Setter
@Entity
public class User {

    /** Unique identifier of the user. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Display name of the user. */
    private String name;

    /**
     * Hashed password used for user authentication.
     *
     * <p>Must never be exposed in API responses.</p>
     */
    @JsonIgnore
    private String password;

    /** Unique email address used to identify the user. */
    @Column(nullable = false, unique = true)
    private String email;

    /**
     * Training sessions belonging to this user.
     *
     * <p>Sessions are automatically deleted when the user
     * is deleted. The relationship is excluded from JSON
     * serialization to prevent circular references.</p>
     */
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Session> sessions = new ArrayList<>();

    /**
     * Boulder routes created and tracked by this user.
     *
     * <p>Boulders are automatically deleted when the user
     * is deleted. The relationship is excluded from JSON
     * serialization to prevent circular references.</p>
     */
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Boulder> boulders = new ArrayList<>();

    public User() {}
}
