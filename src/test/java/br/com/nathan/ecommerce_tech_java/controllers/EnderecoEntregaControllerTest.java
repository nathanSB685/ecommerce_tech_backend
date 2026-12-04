package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.config.TestSecurityConfig;
import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.EnderecoDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.GlobalExceptionHandler;
import br.com.nathan.ecommerce_tech_java.models.Endereco;
import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.models.Role;
import br.com.nathan.ecommerce_tech_java.services.EnderecoEntregaService;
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
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = EnderecoEntregaController.class,
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.JwtAuthFilter.class),
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.SecurityConfig.class)
    }
)
@Import({TestSecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("webmvctest")
@DisplayName("Testes do EnderecoEntregaController")
class EnderecoEntregaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EnderecoEntregaService enderecoEntregaService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String ENDERECOS_URL = "/api/usuarios/me/enderecos";

    private UserDetails usuarioLogado;

    @BeforeEach
    void setUp() {
        usuarioLogado = User.withUsername("joao@email.com")
                .password("senha")
                .roles("CLIENTE")
                .build();
    }

    private EnderecoEntrega criarEnderecoEntregaExemplo() {
        Endereco endereco = new Endereco();
        endereco.setLogradouro("Rua das Flores");
        endereco.setComplemento("Apto 101");
        endereco.setNumero("123");
        endereco.setBairro("Centro");
        endereco.setCidade("São Paulo");
        endereco.setEstado("SP");
        endereco.setCep("01000-000");

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("João Silva");
        usuario.setEmail("joao@email.com");
        usuario.setRole(Role.CLIENTE);

        EnderecoEntrega entrega = new EnderecoEntrega();
        entrega.setId(1L);
        entrega.setUsuario(usuario);
        entrega.setEndereco(endereco);
        entrega.setPrincipal(true);

        return entrega;
    }

    private EnderecoEntregaRegistroDTO criarEnderecoRegistroDTO() {
        EnderecoDTO endereco = new EnderecoDTO(
                "Rua das Flores", "Apto 101", "123", "Centro", "São Paulo", "SP", "01000-000"
        );
        return new EnderecoEntregaRegistroDTO(endereco, true);
    }

    @Nested
    @DisplayName("POST /api/usuarios/me/enderecos - Cadastrar endereço")
    class CadastrarEndereco {

        @Test
        @DisplayName("Deve cadastrar endereço com sucesso")
        void deveCadastrarEnderecoComSucesso() throws Exception {
            // Given
            EnderecoEntregaRegistroDTO dto = criarEnderecoRegistroDTO();
            EnderecoEntrega enderecoSalvo = criarEnderecoEntregaExemplo();

            when(enderecoEntregaService.cadastrar(eq("joao@email.com"), any(EnderecoEntregaRegistroDTO.class)))
                    .thenReturn(enderecoSalvo);

            // When & Then
            mockMvc.perform(post(ENDERECOS_URL)
                            .with(user(usuarioLogado))
                            .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.principal").value(true))
                    .andExpect(jsonPath("$.logradouro").value("Rua das Flores"))
                    .andExpect(jsonPath("$.cidade").value("São Paulo"));

            verify(enderecoEntregaService).cadastrar(eq("joao@email.com"), any(EnderecoEntregaRegistroDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 400 quando dados inválidos")
        void deveRetornar400QuandoDadosInvalidos() throws Exception {
            // Given - JSON sem logradouro obrigatório
            String jsonInvalido = """
                    {
                        "endereco": {
                            "numero": "123",
                            "bairro": "Centro",
                            "cidade": "São Paulo",
                            "estado": "SP",
                            "cep": "01000-000"
                        },
                        "principal": true
                    }
                    """;

            // When & Then
            mockMvc.perform(post(ENDERECOS_URL)
                            .with(user(usuarioLogado))
                            .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
        }
    }

    @Nested
    @DisplayName("GET /api/usuarios/me/enderecos - Listar endereços")
    class ListarEnderecos {

        @Test
        @DisplayName("Deve retornar lista de endereços do usuário")
        void deveRetornarListaDeEnderecosDoUsuario() throws Exception {
            // Given
            EnderecoEntrega endereco = criarEnderecoEntregaExemplo();
            when(enderecoEntregaService.listar("joao@email.com")).thenReturn(List.of(endereco));

            // When & Then
            mockMvc.perform(get(ENDERECOS_URL)
                            .with(user(usuarioLogado))
                            .accept(org.springframework.http.MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].id").value(1))
                    .andExpect(jsonPath("$[0].principal").value(true))
                    .andExpect(jsonPath("$[0].logradouro").value("Rua das Flores"));
        }

        @Test
        @DisplayName("Deve retornar lista vazia quando usuário não tem endereços")
        void deveRetornarListaVaziaQuandoUsuarioNaoTemEnderecos() throws Exception {
            // Given
            when(enderecoEntregaService.listar("joao@email.com")).thenReturn(List.of());

            // When & Then
            mockMvc.perform(get(ENDERECOS_URL)
                            .with(user(usuarioLogado))
                            .accept(org.springframework.http.MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }

    @Nested
    @DisplayName("DELETE /api/usuarios/me/enderecos/{enderecoId} - Excluir endereço")
    class ExcluirEndereco {

        @Test
        @DisplayName("Deve excluir endereço com sucesso")
        void deveExcluirEnderecoComSucesso() throws Exception {
            // Given
            doNothing().when(enderecoEntregaService).deletar("joao@email.com", 1L);

            // When & Then
            mockMvc.perform(delete(ENDERECOS_URL + "/1")
                            .with(user(usuarioLogado)))
                    .andExpect(status().isNoContent());

            verify(enderecoEntregaService).deletar("joao@email.com", 1L);
        }

        @Test
        @DisplayName("Deve retornar 404 quando endereço não encontrado")
        void deveRetornar404QuandoEnderecoNaoEncontrado() throws Exception {
            // Given
            doThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Endereço não encontrado: 999"))
                    .when(enderecoEntregaService).deletar("joao@email.com", 999L);

            // When & Then
            mockMvc.perform(delete(ENDERECOS_URL + "/999")
                            .with(user(usuarioLogado)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Endereço não encontrado: 999"));
        }
    }
}