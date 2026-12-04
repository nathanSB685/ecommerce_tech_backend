package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.config.TestSecurityConfig;
import br.com.nathan.ecommerce_tech_java.dtos.CarrinhoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoAtualizacaoDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.GlobalExceptionHandler;
import br.com.nathan.ecommerce_tech_java.models.CategoriaProduto;
import br.com.nathan.ecommerce_tech_java.services.CarrinhoService;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = CarrinhoController.class,
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.JwtAuthFilter.class),
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.SecurityConfig.class)
    }
)
@Import({TestSecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("webmvctest")
@DisplayName("Testes do CarrinhoController")
class CarrinhoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private CarrinhoService carrinhoService;

    private static final String CARRINHO_URL = "/api/usuarios/me/carrinho";

    private UserDetails usuarioLogado;

    @BeforeEach
    void setUp() {
        usuarioLogado = User.withUsername("joao@email.com")
                .password("senha")
                .roles("CLIENTE")
                .build();
    }

    private ItemCarrinhoDTO criarItemCarrinhoDTO() {
        return new ItemCarrinhoDTO(
                1000L, 10L, "Mouse Gamer", "Logitech",
                CategoriaProduto.PERIFERICOS, "https://exemplo.com/mouse.jpg",
                2, new BigDecimal("299.90"), new BigDecimal("599.80"),
                10
        );
    }

    private CarrinhoRespostaDTO criarCarrinhoRespostaDTO() {
        ItemCarrinhoDTO item = criarItemCarrinhoDTO();
        return new CarrinhoRespostaDTO(
                100L, 1L, List.of(item),
                new BigDecimal("599.80"), 2, false, LocalDateTime.now()
        );
    }

    private CarrinhoRespostaDTO criarCarrinhoVazioDTO() {
        return new CarrinhoRespostaDTO(
                200L, 1L, List.of(),
                BigDecimal.ZERO, 0, true, LocalDateTime.now()
        );
    }

    @Nested
    @DisplayName("GET /api/usuarios/me/carrinho - Obter carrinho")
    class ObterCarrinho {

        @Test
        @DisplayName("Deve retornar carrinho do usuário autenticado")
        void deveRetornarCarrinhoDoUsuarioAutenticado() throws Exception {
            // Given
            CarrinhoRespostaDTO carrinho = criarCarrinhoRespostaDTO();
            when(carrinhoService.obterCarrinho("joao@email.com")).thenReturn(carrinho);

            // When & Then
            mockMvc.perform(get(CARRINHO_URL)
                            .with(user(usuarioLogado))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(100))
                    .andExpect(jsonPath("$.usuarioId").value(1))
                    .andExpect(jsonPath("$.itens").isArray())
                    .andExpect(jsonPath("$.itens[0].produtoId").value(10))
                    .andExpect(jsonPath("$.itens[0].quantidade").value(2))
                    .andExpect(jsonPath("$.total").value(599.80));
        }

        @Test
        @DisplayName("Deve retornar carrinho vazio quando não existe")
        void deveRetornarCarrinhoVazioQuandoNaoExiste() throws Exception {
            // Given
            CarrinhoRespostaDTO carrinhoVazio = criarCarrinhoVazioDTO();
            when(carrinhoService.obterCarrinho("joao@email.com")).thenReturn(carrinhoVazio);

            // When & Then
            mockMvc.perform(get(CARRINHO_URL)
                            .with(user(usuarioLogado))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.vazio").value(true))
                    .andExpect(jsonPath("$.itens").isEmpty());
        }
    }

    @Nested
    @DisplayName("POST /api/usuarios/me/carrinho/itens - Adicionar item")
    class AdicionarItem {

        @Test
        @DisplayName("Deve adicionar item ao carrinho com sucesso")
        void deveAdicionarItemAoCarrinhoComSucesso() throws Exception {
            // Given
            ItemCarrinhoRegistroDTO dto = new ItemCarrinhoRegistroDTO(10L, 2);
            ItemCarrinhoDTO itemSalvo = criarItemCarrinhoDTO();

            when(carrinhoService.adicionarItem(eq("joao@email.com"), any(ItemCarrinhoRegistroDTO.class)))
                    .thenReturn(itemSalvo);

            // When & Then
            mockMvc.perform(post(CARRINHO_URL + "/itens")
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.produtoId").value(10))
                    .andExpect(jsonPath("$.quantidade").value(2))
                    .andExpect(jsonPath("$.precoUnitario").value(299.90));

            verify(carrinhoService).adicionarItem(eq("joao@email.com"), any(ItemCarrinhoRegistroDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 422 quando estoque insuficiente")
        void deveRetornar422QuandoEstoqueInsuficiente() throws Exception {
            // Given
            ItemCarrinhoRegistroDTO dto = new ItemCarrinhoRegistroDTO(10L, 15);
            when(carrinhoService.adicionarItem(eq("joao@email.com"), any(ItemCarrinhoRegistroDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException(
                            "Estoque insuficiente para 'Mouse Gamer'. Disponível: 10, Solicitado: 15"));

            // When & Then
            mockMvc.perform(post(CARRINHO_URL + "/itens")
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensagem").value("Estoque insuficiente para 'Mouse Gamer'. Disponível: 10, Solicitado: 15"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando produto não encontrado")
        void deveRetornar404QuandoProdutoNaoEncontrado() throws Exception {
            // Given
            ItemCarrinhoRegistroDTO dto = new ItemCarrinhoRegistroDTO(999L, 1);
            when(carrinhoService.adicionarItem(eq("joao@email.com"), any(ItemCarrinhoRegistroDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Produto não encontrado: 999"));

            // When & Then
            mockMvc.perform(post(CARRINHO_URL + "/itens")
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Produto não encontrado: 999"));
        }

        @Test
        @DisplayName("Deve retornar 400 quando dados inválidos")
        void deveRetornar400QuandoDadosInvalidos() throws Exception {
            // Given - quantidade negativa
            String jsonInvalido = """
                    {
                        "produtoId": 10,
                        "quantidade": -1
                    }
                    """;

            // When & Then
            mockMvc.perform(post(CARRINHO_URL + "/itens")
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
        }
    }

    @Nested
    @DisplayName("PUT /api/usuarios/me/carrinho/itens/{itemId} - Atualizar quantidade")
    class AtualizarQuantidade {

        @Test
        @DisplayName("Deve atualizar quantidade com sucesso")
        void deveAtualizarQuantidadeComSucesso() throws Exception {
            // Given
            ItemCarrinhoAtualizacaoDTO dto = new ItemCarrinhoAtualizacaoDTO(5);
            ItemCarrinhoDTO itemAtualizado = criarItemCarrinhoDTO();

            when(carrinhoService.atualizarQuantidade(eq("joao@email.com"), eq(1000L), any(ItemCarrinhoAtualizacaoDTO.class)))
                    .thenReturn(itemAtualizado);

            // When & Then
            mockMvc.perform(put(CARRINHO_URL + "/itens/1000")
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.quantidade").value(2)); // valor do mock
        }

        @Test
        @DisplayName("Deve retornar 422 quando estoque insuficiente")
        void deveRetornar422QuandoEstoqueInsuficiente() throws Exception {
            // Given
            ItemCarrinhoAtualizacaoDTO dto = new ItemCarrinhoAtualizacaoDTO(15);
            when(carrinhoService.atualizarQuantidade(eq("joao@email.com"), eq(1000L), any(ItemCarrinhoAtualizacaoDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException("Estoque insuficiente"));

            // When & Then
            mockMvc.perform(put(CARRINHO_URL + "/itens/1000")
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensagem").value("Estoque insuficiente"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando item não encontrado")
        void deveRetornar404QuandoItemNaoEncontrado() throws Exception {
            // Given
            ItemCarrinhoAtualizacaoDTO dto = new ItemCarrinhoAtualizacaoDTO(5);
            when(carrinhoService.atualizarQuantidade(eq("joao@email.com"), eq(9999L), any(ItemCarrinhoAtualizacaoDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Item do carrinho não encontrado: 9999"));

            // When & Then
            mockMvc.perform(put(CARRINHO_URL + "/itens/9999")
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Item do carrinho não encontrado: 9999"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/usuarios/me/carrinho/itens/{itemId} - Remover item")
    class RemoverItem {

        @Test
        @DisplayName("Deve remover item com sucesso")
        void deveRemoverItemComSucesso() throws Exception {
            // Given
            doNothing().when(carrinhoService).removerItem("joao@email.com", 1000L);

            // When & Then
            mockMvc.perform(delete(CARRINHO_URL + "/itens/1000")
                            .with(user(usuarioLogado)))
                    .andExpect(status().isNoContent());

            verify(carrinhoService).removerItem("joao@email.com", 1000L);
        }

        @Test
        @DisplayName("Deve retornar 404 quando item não encontrado")
        void deveRetornar404QuandoItemNaoEncontrado() throws Exception {
            // Given
            doThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Item do carrinho não encontrado: 9999"))
                    .when(carrinhoService).removerItem("joao@email.com", 9999L);

            // When & Then
            mockMvc.perform(delete(CARRINHO_URL + "/itens/9999")
                            .with(user(usuarioLogado)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Item do carrinho não encontrado: 9999"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/usuarios/me/carrinho - Limpar carrinho")
    class LimparCarrinho {

        @Test
        @DisplayName("Deve limpar carrinho com sucesso")
        void deveLimparCarrinhoComSucesso() throws Exception {
            // Given
            doNothing().when(carrinhoService).limparCarrinho("joao@email.com");

            // When & Then
            mockMvc.perform(delete(CARRINHO_URL)
                            .with(user(usuarioLogado)))
                    .andExpect(status().isNoContent());

            verify(carrinhoService).limparCarrinho("joao@email.com");
        }
    }
}