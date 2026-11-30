package com.prueba.pruebatp.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Datos generales para ver (http://localhost:8080/swagger-ui.html).
 * <p>
 * Declara el esquema de seguridad Bearer: con el botón <b>Authorize</b> se pega el token que devuelve el login
 * y Swagger lo manda en todos los pedidos.
 */
@Configuration
public class OpenApiConfig {

    /** Nombre del esquema; los endpoints públicos lo anulan con {@code @SecurityRequirements}. */
    public static final String ESQUEMA_TOKEN = "token";

    @Bean
    public OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Capit@l Humano - API")
                        .version("1.0")
                        .description("API REST del sistema de evaluación de candidatos. "
                                + "TP Desarrollo de Software 2026 - UTN FRSF - Grupo 17. "
                                + "Para probar: hacer login en /api/auth, copiar el token y pegarlo en Authorize."))
                .components(new Components().addSecuritySchemes(ESQUEMA_TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_TOKEN));
    }
}
