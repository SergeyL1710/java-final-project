package ru.skillbox.eventify.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SCHEME = "bearerAuth";
    private static final String USER_SCHEME = "userAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Eventify API")
                        .version("v0"))
                .components(new Components()
                        // bearerAuth — админские эндпоинты (/admin/**)
                        .addSecuritySchemes(SCHEME, bearerScheme())
                        // userAuth — пользовательские эндпоинты (/bookings/**, /user/**),
                        // имя схемы из исходной спецификации api/openapi.yaml
                        .addSecuritySchemes(USER_SCHEME, bearerScheme()))
                // bearerAuth по умолчанию — покрывает /events и /auth,
                // у контроллеров со своей аннотацией она переопределяется
                .addSecurityItem(new SecurityRequirement().addList(SCHEME));
    }

    /**
     * Обе схемы — один и тот же JWT: различие только в именовании,
     * как в исходном openapi.yaml (userAuth у пользовательских, bearerAuth у админских).
     */
    private SecurityScheme bearerScheme() {
        return new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT");
    }
}


