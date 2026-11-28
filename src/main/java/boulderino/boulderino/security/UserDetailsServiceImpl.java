package boulderino.boulderino.security;

import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Custom implementation of Spring Security's UserDetailsService.
 *
 * <p>Loads user account information from the database and converts it
 * into a UserDetails object used by Spring Security for authentication.</p>
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Loads a user by their email address.
     *
     * <p>Retrieves the user from the database and provides Spring Security
     * with their email address, encoded password, and assigned role.</p>
     *
     * @param email the email address used to identify the user
     * @return the user details required by Spring Security
     * @throws UsernameNotFoundException if no user with the specified email address exists
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository
            .findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
            .password(user.getPassword())
            .roles("USER")
            .build();
    }
}
