package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.config.TestSecurityConfig;
import br.com.nathan.ecommerce_tech_java.dtos.LoginDTO;
import br.com.nathan.ecommerce_tech_java.dtos.TokenRespostaDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.GlobalExceptionHandler;
import br.com.nathan.ecommerce_tech_java.services.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = AuthController.class,
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.JwtAuthFilter.class),
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.SecurityConfig.class)
    }
)
@Import({TestSecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("webmvctest")
@DisplayName("Testes do AuthController")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private JwtService jwtService;

    private static final String LOGIN_URL = "/api/auth/login";

    private UserDetails usuarioValido;

    @Nested
    @DisplayName("POST /api/auth/login")
    class Login {

        @Test
        @DisplayName("Deve retornar token JWT quando credenciais válidas")
        void deveRetornarTokenQuandoCredenciaisValidas() throws Exception {
            // Given
            usuarioValido = User.withUsername("joao@email.com")
                    .password("senha")
                    .roles("CLIENTE")
                    .build();

            LoginDTO loginDTO = new LoginDTO("joao@email.com", "SenhaForte@123");

            when(authenticationManager.authenticate(any())).thenReturn(
                    new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                            usuarioValido, null
                    )
            );
            when(jwtService.gerarToken(any(UserDetails.class))).thenReturn("eyJhbGciOiJIUzI1NiJ9...");
            when(jwtService.getExpiracaoSegundos()).thenReturn(3600L);

            // When & Then
            mockMvc.perform(post(LOGIN_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").value("eyJhbGciOiJIUzI1NiJ9..."))
                    .andExpect(jsonPath("$.expiraEmSegundos").value(3600));

            verify(authenticationManager).authenticate(any());
            verify(jwtService).gerarToken(any(UserDetails.class));
        }

        @Test
        @DisplayName("Deve retornar 401 quando credenciais inválidas")
        void deveRetornar401QuandoCredenciaisInvalidas() throws Exception {
            // Given
            LoginDTO loginDTO = new LoginDTO("joao@email.com", "senhaErrada");

            when(authenticationManager.authenticate(any()))
                    .thenThrow(new BadCredentialsException("Bad credentials"));

            // When & Then
            mockMvc.perform(post(LOGIN_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginDTO)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.mensagem").value("Não autenticado. Faça login para continuar."));
        }

        @Test
        @DisplayName("Deve retornar 400 quando e-mail não informado")
        void deveRetornar400QuandoEmailNaoInformado() throws Exception {
            // Given
            String jsonInvalido = """
                    {
                        "senha": "SenhaForte@123"
                    }
                    """;

            // When & Then
            mockMvc.perform(post(LOGIN_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
        }

        @Test
        @DisplayName("Deve retornar 400 quando senha não informada")
        void deveRetornar400QuandoSenhaNaoInformada() throws Exception {
            // Given
            String jsonInvalido = """
                    {
                        "email": "joao@email.com"
                    }
                    """;

            // When & Then
            mockMvc.perform(post(LOGIN_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
        }
    }
}