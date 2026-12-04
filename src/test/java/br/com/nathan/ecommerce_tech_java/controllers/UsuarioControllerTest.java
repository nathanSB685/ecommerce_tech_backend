package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.config.TestSecurityConfig;
import br.com.nathan.ecommerce_tech_java.dtos.UsuarioRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.UsuarioRespostaDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.GlobalExceptionHandler;
import br.com.nathan.ecommerce_tech_java.models.Role;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.services.UsuarioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = UsuarioController.class,
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.JwtAuthFilter.class),
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.SecurityConfig.class)
    }
)
@Import({TestSecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("webmvctest")
@DisplayName("Testes do UsuarioController")
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private UsuarioService usuarioService;

    private static final String USUARIOS_URL = "/api/usuarios";

    private UserDetails usuarioLogado;
    private UserDetails adminLogado;

    @BeforeEach
    void setUp() {
        usuarioLogado = User.withUsername("joao@email.com")
                .password("senha")
                .roles("CLIENTE")
                .build();

        adminLogado = User.withUsername("admin@email.com")
                .password("senha")
                .roles("ADMIN")
                .build();
    }

    private UsuarioRegistroDTO criarUsuarioRegistroDTO() {
        return new UsuarioRegistroDTO(
                "João Silva",
                "52998224725",
                "joao@email.com",
                "11999999999",
                "SenhaForte@123"
        );
    }

    private Usuario criarUsuarioExemplo() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("João Silva");
        usuario.setCpf("52998224725");
        usuario.setEmail("joao@email.com");
        usuario.setCelular("11999999999");
        usuario.setSenha("senhaHasheada");
        usuario.setRole(Role.CLIENTE);
        usuario.setDataCriacao(LocalDateTime.now());
        return usuario;
    }

    private UsuarioRespostaDTO criarUsuarioRespostaDTO() {
        return new UsuarioRespostaDTO(
                1L,
                "João Silva",
                "joao@email.com",
                "11999999999",
                LocalDateTime.now()
        );
    }

    @Nested
    @DisplayName("POST /api/usuarios - Cadastrar (público)")
    class CadastrarUsuario {

        @Test
        @DisplayName("Deve cadastrar usuário com sucesso")
        void deveCadastrarUsuarioComSucesso() throws Exception {
            // Given
            UsuarioRegistroDTO dto = criarUsuarioRegistroDTO();
            Usuario usuarioCriado = criarUsuarioExemplo();

            when(usuarioService.cadastrarUsuario(any(UsuarioRegistroDTO.class))).thenReturn(usuarioCriado);

            // When & Then
            mockMvc.perform(post(USUARIOS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.nome").value("João Silva"))
                    .andExpect(jsonPath("$.email").value("joao@email.com"))
                    .andExpect(jsonPath("$.celular").value("11999999999"));

            verify(usuarioService).cadastrarUsuario(any(UsuarioRegistroDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 409 quando CPF já existe")
        void deveRetornar409QuandoCpfJaExiste() throws Exception {
            // Given
            UsuarioRegistroDTO dto = criarUsuarioRegistroDTO();
            when(usuarioService.cadastrarUsuario(any(UsuarioRegistroDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.ConflitoException("Este CPF já está cadastrado no sistema."));

            // When & Then
            mockMvc.perform(post(USUARIOS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.mensagem").value("Este CPF já está cadastrado no sistema."));
        }

        @Test
        @DisplayName("Deve retornar 409 quando e-mail já existe")
        void deveRetornar409QuandoEmailJaExiste() throws Exception {
            // Given
            UsuarioRegistroDTO dto = criarUsuarioRegistroDTO();
            when(usuarioService.cadastrarUsuario(any(UsuarioRegistroDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.ConflitoException("Este e-mail já está em uso."));

            // When & Then
            mockMvc.perform(post(USUARIOS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.mensagem").value("Este e-mail já está em uso."));
        }

        @Test
        @DisplayName("Deve retornar 400 quando dados inválidos")
        void deveRetornar400QuandoDadosInvalidos() throws Exception {
            // Given - JSON sem campos obrigatórios
            String jsonInvalido = """
                    {
                        "nome": "João"
                    }
                    """;

            // When & Then
            mockMvc.perform(post(USUARIOS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
        }
    }

    @Nested
    @DisplayName("GET /api/usuarios/me - Meus dados (autenticado)")
    class MeusDados {

        @Test
        @DisplayName("Deve retornar dados do usuário autenticado")
        void deveRetornarDadosDoUsuarioAutenticado() throws Exception {
            // Given
            when(usuarioService.buscarPorEmail("joao@email.com")).thenReturn(criarUsuarioExemplo());

            // When & Then
            mockMvc.perform(get(USUARIOS_URL + "/me")
                            .with(user(usuarioLogado))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.nome").value("João Silva"))
                    .andExpect(jsonPath("$.email").value("joao@email.com"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/usuarios/me - Excluir minha conta (autenticado)")
    class ExcluirMinhaConta {

        @Test
        @DisplayName("Deve excluir conta do usuário autenticado")
        void deveExcluirContaDoUsuarioAutenticado() throws Exception {
            // Given
            doNothing().when(usuarioService).deletarPorEmail("joao@email.com");

            // When & Then
            mockMvc.perform(delete(USUARIOS_URL + "/me")
                            .with(user(usuarioLogado)))
                    .andExpect(status().isNoContent());

            verify(usuarioService).deletarPorEmail("joao@email.com");
        }
    }

    @Nested
    @DisplayName("GET /api/usuarios/{id} - Buscar por ID (ADMIN)")
    class BuscarPorIdAdmin {

        @Test
        @DisplayName("Deve retornar usuário quando encontrado")
        void deveRetornarUsuarioQuandoEncontrado() throws Exception {
            // Given
            when(usuarioService.buscarPorId(1L)).thenReturn(criarUsuarioExemplo());

            // When & Then
            mockMvc.perform(get(USUARIOS_URL + "/1")
                            .with(user(adminLogado))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.nome").value("João Silva"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando usuário não encontrado")
        void deveRetornar404QuandoUsuarioNaoEncontrado() throws Exception {
            // Given
            when(usuarioService.buscarPorId(999L))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Usuário não encontrado: 999"));

            // When & Then
            mockMvc.perform(get(USUARIOS_URL + "/999")
                            .with(user(adminLogado))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Usuário não encontrado: 999"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/usuarios/{id} - Excluir por ID (ADMIN)")
    class DeletarPorIdAdmin {

        @Test
        @DisplayName("Deve excluir usuário quando existe")
        void deveExcluirUsuarioQuandoExiste() throws Exception {
            // Given
            doNothing().when(usuarioService).deletar(1L);

            // When & Then
            mockMvc.perform(delete(USUARIOS_URL + "/1")
                            .with(user(adminLogado)))
                    .andExpect(status().isNoContent());

            verify(usuarioService).deletar(1L);
        }

        @Test
        @DisplayName("Deve retornar 404 quando usuário não existe")
        void deveRetornar404QuandoUsuarioNaoExiste() throws Exception {
            // Given
            doThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Usuário não encontrado: 999"))
                    .when(usuarioService).deletar(999L);

            // When & Then
            mockMvc.perform(delete(USUARIOS_URL + "/999")
                            .with(user(adminLogado)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Usuário não encontrado: 999"));
        }
    }
}