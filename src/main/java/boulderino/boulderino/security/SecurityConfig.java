package boulderino.boulderino.security;

import boulderino.boulderino.config.CorsConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configures the application's Spring Security settings.
 *
 * <p>Defines HTTP access rules, stateless session management,
 * password encoding, and JWT-based request authentication.</p>
 */
@Configuration
public class SecurityConfig {

    /**
     * Configures the HTTP security filter chain.
     *
     * <p>Disables CSRF protection, enables CORS, configures stateless
     * session management, defines public and protected endpoints,
     * and registers the JWT authentication filter.</p>
     *
     * @param http the HTTP security configuration
     * @param jwtAuthenticationFilter the filter responsible for JWT authentication
     * @param corsConfig the application's CORS configuration
     * @return the configured security filter chain
     * @throws Exception if the security configuration cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        JwtAuthenticationFilter jwtAuthenticationFilter,
        CorsConfig corsConfig
    ) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfig.corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth ->
                auth
                    // Only allow public access to login, registration, and API documentation.
                    .requestMatchers("/", "/api/auth/login", "/api/auth/register", "/swagger-ui/**", "/v3/api-docs/**")
                    .permitAll()
                    .anyRequest()
                    .authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Provides the password encoder used for securely hashing passwords.
     *
     * @return a delegating password encoder that supports multiple encoding formats
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * Exposes the application's authentication manager as a Spring bean.
     *
     * @param configuration the authentication configuration
     * @return the configured authentication manager
     * @throws Exception if the authentication manager cannot be retrieved
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * Creates the JWT authentication filter with its required dependencies.
     *
     * @param jwtService the service responsible for generating and validating JWTs
     * @param userDetailsService the service used to load user details
     * @return the configured JWT authentication filter
     */
    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(
        JwtService jwtService,
        UserDetailsService userDetailsService
    ) {
        return new JwtAuthenticationFilter(jwtService, userDetailsService);
    }
}
