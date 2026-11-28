package boulderino.boulderino.controller;

import boulderino.boulderino.dto.LoginRequestDTO;
import boulderino.boulderino.dto.LoginResponseDTO;
import boulderino.boulderino.dto.RegisterRequestDTO;
import boulderino.boulderino.dto.UserResponseDTO;
import boulderino.boulderino.entity.User;
import boulderino.boulderino.repository.UserRepository;
import boulderino.boulderino.security.JwtService;
import boulderino.boulderino.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller responsible for user authentication and account management.
 *
 * <p>Provides endpoints for user registration, login, and account deletion.
 * Authentication is handled using Spring Security and JSON Web Tokens (JWT).</p>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public AuthController(
        UserService userService,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        UserRepository userRepository
    ) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    /**
     * Registers a new user account.
     *
     * <p>Validates the registration request, creates the user account,
     * and returns the public user information without sensitive data.</p>
     *
     * @param request the validated registration data
     * @return a response containing the created user's information and HTTP 201 status
     */
    @Operation(summary = "Register a new user account")
    @PostMapping("/register")
    public ResponseEntity<UserResponseDTO> register(@Valid @RequestBody RegisterRequestDTO request) {
        User user = userService.registerUser(request);

        UserResponseDTO response = new UserResponseDTO();
        response.setId(user.getId());
        response.setName(user.getName());
        response.setEmail(user.getEmail());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Authenticates a user and generates a JWT.
     *
     * <p>Validates the supplied credentials using the authentication manager.
     * If authentication succeeds, a signed JWT is generated and returned.</p>
     *
     * @param request the login credentials
     * @return a response containing the JWT and HTTP 200 status,
     *         or HTTP 401 if authentication fails
     */
    @Operation(summary = "Authenticate a user and receive a JWT")
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );

            String token = jwtService.generateToken(request.getEmail());

            return ResponseEntity.ok(new LoginResponseDTO(token));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    /**
     * Deletes the account of the currently authenticated user.
     *
     * <p>Checks whether the requested account ID belongs to the authenticated user.
     * Access is denied if the IDs do not match.</p>
     *
     * @param id the ID of the account to delete
     * @param authentication the authentication information of the current user
     * @return HTTP 204 if the account was deleted, or HTTP 403 if the user
     *         attempts to delete another user's account
     */
    @Operation(summary = "Delete own user account")
    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Authentication authentication) {
        User currentUser = userRepository
            .findByEmail(authentication.getName())
            .orElseThrow(() -> new RuntimeException("User not found"));

        if (!currentUser.getId().equals(id)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
