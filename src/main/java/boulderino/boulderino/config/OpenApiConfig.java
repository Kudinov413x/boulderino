package boulderino.boulderino.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the OpenAPI documentation for the application.
 *
 * <p>Defines the JWT bearer authentication scheme used to authorize
 * requests through the Swagger UI.</p>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Creates the custom OpenAPI configuration.
     *
     * <p>Registers an HTTP bearer authentication scheme using JWT
     * for documenting and testing secured API endpoints.</p>
     *
     * @return the configured OpenAPI specification
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI().components(
            new Components().addSecuritySchemes(
                "bearerAuth",
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
            )
        );
    }
}
