package com.orbone.server.global.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {

        String jwtSchemeName = "JWT";

        SecurityRequirement securityRequirement =
                new SecurityRequirement().addList(jwtSchemeName);

        SecurityScheme securityScheme =
                new SecurityScheme()
                        .name("Authorization")
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT");

        return new OpenAPI()
                .info(
                        new Info()
                                .title("Orbone API")
                                .version("1.0.0")
                )
                .addSecurityItem(securityRequirement)
                .schemaRequirement(jwtSchemeName, securityScheme);
    }
}
