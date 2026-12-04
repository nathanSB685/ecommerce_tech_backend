package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.config.TestSecurityConfig;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemPedidoDTO;
import br.com.nathan.ecommerce_tech_java.dtos.EnderecoDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.GlobalExceptionHandler;
import br.com.nathan.ecommerce_tech_java.models.StatusPedido;
import br.com.nathan.ecommerce_tech_java.services.PedidoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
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
    controllers = PedidoController.class,
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.JwtAuthFilter.class),
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.SecurityConfig.class)
    }
)
@Import({TestSecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("webmvctest")
@DisplayName("Testes do PedidoController (usuário)")
class PedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private PedidoService pedidoService;

    private static final String PEDIDOS_URL = "/api/usuarios/me/pedidos";

    private UserDetails usuarioLogado;

    @BeforeEach
    void setUp() {
        usuarioLogado = User.withUsername("joao@email.com")
                .password("senha")
                .roles("CLIENTE")
                .build();
    }

    private ItemPedidoDTO criarItemPedidoDTO() {
        return new ItemPedidoDTO(
                1L, 10L, "Mouse Gamer", "Logitech",
                br.com.nathan.ecommerce_tech_java.models.CategoriaProduto.PERIFERICOS,
                "https://exemplo.com/mouse.jpg",
                2, new BigDecimal("299.90"), new BigDecimal("599.80")
        );
    }

    private EnderecoDTO criarEnderecoDTO() {
        return new EnderecoDTO(
                "Rua das Flores", "Apto 101", "123", "Centro", "São Paulo", "SP", "01000-000"
        );
    }

    private PedidoRespostaDTO criarPedidoRespostaDTO() {
        ItemPedidoDTO item = criarItemPedidoDTO();
        EnderecoDTO endereco = criarEnderecoDTO();
        LocalDateTime agora = LocalDateTime.now();
        return new PedidoRespostaDTO(
                1L, 1L, "João Silva", "joao@email.com",
                List.of(item), endereco,
                StatusPedido.PENDENTE, new BigDecimal("599.80"), 2,
                agora, agora, null, null, null, null, null, null
        );
    }

    @Nested
    @DisplayName("POST /api/usuarios/me/pedidos - Criar pedido")
    class CriarPedido {

        @Test
        @DisplayName("Deve criar pedido com sucesso")
        void deveCriarPedidoComSucesso() throws Exception {
            // Given
            PedidoRegistroDTO dto = new PedidoRegistroDTO(100L);
            PedidoRespostaDTO pedido = criarPedidoRespostaDTO();

            when(pedidoService.criarPedido(eq("joao@email.com"), any(PedidoRegistroDTO.class)))
                    .thenReturn(pedido);

            // When & Then
            mockMvc.perform(post(PEDIDOS_URL)
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.status").value("PENDENTE"))
                    .andExpect(jsonPath("$.total").value(599.80));

            verify(pedidoService).criarPedido(eq("joao@email.com"), any(PedidoRegistroDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 422 quando carrinho vazio")
        void deveRetornar422QuandoCarrinhoVazio() throws Exception {
            // Given
            PedidoRegistroDTO dto = new PedidoRegistroDTO(100L);
            when(pedidoService.criarPedido(eq("joao@email.com"), any(PedidoRegistroDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException("Carrinho vazio. Adicione itens antes de finalizar o pedido."));

            // When & Then
            mockMvc.perform(post(PEDIDOS_URL)
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensagem").value("Carrinho vazio. Adicione itens antes de finalizar o pedido."));
        }

        @Test
        @DisplayName("Deve retornar 404 quando endereço não encontrado")
        void deveRetornar404QuandoEnderecoNaoEncontrado() throws Exception {
            // Given
            PedidoRegistroDTO dto = new PedidoRegistroDTO(999L);
            when(pedidoService.criarPedido(eq("joao@email.com"), any(PedidoRegistroDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Endereço de entrega não encontrado: 999"));

            // When & Then
            mockMvc.perform(post(PEDIDOS_URL)
                            .with(user(usuarioLogado))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /api/usuarios/me/pedidos - Listar meus pedidos")
    class ListarMeusPedidos {

        @Test
        @DisplayName("Deve retornar página de pedidos do usuário")
        void deveRetornarPaginaDePedidosDoUsuario() throws Exception {
            // Given
            PedidoRespostaDTO pedido = criarPedidoRespostaDTO();
            Page<PedidoRespostaDTO> page = new PageImpl<>(List.of(pedido), PageRequest.of(0, 20), 1);

            when(pedidoService.listarMeusPedidosPaginado(eq("joao@email.com"), any()))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PEDIDOS_URL)
                            .with(user(usuarioLogado))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content[0].id").value(1))
                    .andExpect(jsonPath("$.content[0].status").value("PENDENTE"))
                    .andExpect(jsonPath("$.totalElements").value(1));
        }

        @Test
        @DisplayName("Deve aplicar paginação customizada")
        void deveAplicarPaginacaoCustomizada() throws Exception {
            // Given
            PedidoRespostaDTO pedido = criarPedidoRespostaDTO();
            Page<PedidoRespostaDTO> page = new PageImpl<>(List.of(pedido), PageRequest.of(1, 5), 10);

            when(pedidoService.listarMeusPedidosPaginado(eq("joao@email.com"), any()))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PEDIDOS_URL)
                            .with(user(usuarioLogado))
                            .param("page", "1")
                            .param("size", "5")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.number").value(1))
                    .andExpect(jsonPath("$.size").value(5));
        }
    }

    @Nested
    @DisplayName("GET /api/usuarios/me/pedidos/{pedidoId} - Buscar meu pedido")
    class BuscarMeuPedido {

        @Test
        @DisplayName("Deve retornar pedido quando pertence ao usuário")
        void deveRetornarPedidoQuandoPertenceAoUsuario() throws Exception {
            // Given
            PedidoRespostaDTO pedido = criarPedidoRespostaDTO();
            when(pedidoService.buscarMeuPedidoPorId("joao@email.com", 1L)).thenReturn(pedido);

            // When & Then
            mockMvc.perform(get(PEDIDOS_URL + "/1")
                            .with(user(usuarioLogado))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.status").value("PENDENTE"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando pedido não pertence ao usuário")
        void deveRetornar404QuandoPedidoNaoPertenceAoUsuario() throws Exception {
            // Given
            when(pedidoService.buscarMeuPedidoPorId("joao@email.com", 999L))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Pedido não encontrado: 999"));

            // When & Then
            mockMvc.perform(get(PEDIDOS_URL + "/999")
                            .with(user(usuarioLogado))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("DELETE /api/usuarios/me/pedidos/{pedidoId} - Cancelar meu pedido")
    class CancelarMeuPedido {

        @Test
        @DisplayName("Deve cancelar pedido PENDENTE com sucesso")
        void deveCancelarPedidoPendenteComSucesso() throws Exception {
            // Given
            doNothing().when(pedidoService).cancelarMeuPedido("joao@email.com", 1L);

            // When & Then
            mockMvc.perform(delete(PEDIDOS_URL + "/1")
                            .with(user(usuarioLogado)))
                    .andExpect(status().isNoContent());

            verify(pedidoService).cancelarMeuPedido("joao@email.com", 1L);
        }

        @Test
        @DisplayName("Deve retornar 422 quando pedido não pode ser cancelado")
        void deveRetornar422QuandoPedidoNaoPodeSerCancelado() throws Exception {
            // Given
            doThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException("Pedido não pode ser cancelado. Status atual: ENTREGUE"))
                    .when(pedidoService).cancelarMeuPedido("joao@email.com", 1L);

            // When & Then
            mockMvc.perform(delete(PEDIDOS_URL + "/1")
                            .with(user(usuarioLogado)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensagem").value("Pedido não pode ser cancelado. Status atual: ENTREGUE"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando pedido não encontrado")
        void deveRetornar404QuandoPedidoNaoEncontrado() throws Exception {
            // Given
            doThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Pedido não encontrado: 999"))
                    .when(pedidoService).cancelarMeuPedido("joao@email.com", 999L);

            // When & Then
            mockMvc.perform(delete(PEDIDOS_URL + "/999")
                            .with(user(usuarioLogado)))
                    .andExpect(status().isNotFound());
        }
    }
}