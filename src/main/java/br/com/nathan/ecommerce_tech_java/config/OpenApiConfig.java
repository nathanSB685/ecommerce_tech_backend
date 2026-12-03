package br.com.nathan.ecommerce_tech_java.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Ecommerce Tech API")
                        .version("v1")
                        .description("""
                            API REST para e-commerce com Spring Boot.

                            ## Autenticação
                            Use o endpoint `POST /api/auth/login` para obter um token JWT.
                            Em seguida, clique no botão **Authorize** (🔒) no topo desta página
                            e insira: `Bearer <seu-token>`

                            ## Perfis de Acesso
                            - **CLIENTE**: endpoints sob `/api/usuarios/me/**` e `/api/produtos/**` (GET)
                            - **ADMIN**: todos os endpoints, incluindo `/api/admin/**` e `/api/produtos/**` (POST/PUT/DELETE)
                            """)
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Desenvolvimento local"),
                        new Server().url("https://api.seudominio.com").description("Produção")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Insira o token JWT obtido no login. Exemplo: `Bearer eyJhbGciOiJIUzI1NiIs...`")));
    }
}