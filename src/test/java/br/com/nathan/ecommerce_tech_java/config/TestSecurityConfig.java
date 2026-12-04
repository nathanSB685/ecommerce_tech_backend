package br.com.nathan.ecommerce_tech_java.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuração de segurança compartilhada para testes @WebMvcTest.
 * Desabilita CSRF e permite todas as requisições para facilitar testes de controller.
 *
 * Este profile é ativado apenas nos testes @WebMvcTest via @ActiveProfiles("webmvctest")
 * para evitar conflitos com o SecurityConfig principal em @SpringBootTest.
 */
@Configuration
@EnableWebSecurity
@Profile("webmvctest")
public class TestSecurityConfig {

    @Bean
    public SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }
}