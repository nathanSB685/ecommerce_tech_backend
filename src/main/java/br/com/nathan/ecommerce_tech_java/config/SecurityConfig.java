package br.com.nathan.ecommerce_tech_java.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // API REST stateless (sem sessão nem cookies), então CSRF não se aplica
                .csrf(AbstractHttpConfigurer::disable)
                // Usa o CorsConfig existente; sem isso o preflight pode ser barrado pela segurança
                .cors(Customizer.withDefaults())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sem tela de login nem popup de Basic Auth: a autenticação será via JWT
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll() // preflight do CORS
                        .requestMatchers(HttpMethod.POST, "/api/usuarios").permitAll() // cadastro
                        // .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll() // liberar na etapa do JWT
                        .requestMatchers(HttpMethod.GET, "/api/produtos/**").permitAll() // catálogo público
                        .requestMatchers("/api/produtos/**").hasRole("ADMIN") // criar/editar/apagar
                        .anyRequest().authenticated()
                )
                // Erros de segurança em JSON, em vez de corpo vazio
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) ->
                                escreverErro(response, 401, "Não autenticado. Faça login para continuar."))
                        .accessDeniedHandler((request, response, e) ->
                                escreverErro(response, 403, "Você não tem permissão para acessar este recurso."))
                );
        return http.build();
    }

    private void escreverErro(jakarta.servlet.http.HttpServletResponse response, int status, String mensagem)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":" + status + ",\"erro\":\"" + mensagem + "\"}");
    }
}