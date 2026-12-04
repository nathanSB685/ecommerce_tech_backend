package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.config.TestSecurityConfig;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoAtualizacaoStatusDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemPedidoDTO;
import br.com.nathan.ecommerce_tech_java.dtos.EnderecoDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.GlobalExceptionHandler;
import br.com.nathan.ecommerce_tech_java.models.StatusPedido;
import br.com.nathan.ecommerce_tech_java.services.PedidoService;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = AdminPedidoController.class,
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.JwtAuthFilter.class),
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.SecurityConfig.class)
    }
)
@Import({TestSecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("webmvctest")
@DisplayName("Testes do AdminPedidoController")
class AdminPedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private PedidoService pedidoService;

    private static final String ADMIN_PEDIDOS_URL = "/api/admin/pedidos";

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

    private PedidoRespostaDTO criarPedidoRespostaDTO(StatusPedido status) {
        ItemPedidoDTO item = criarItemPedidoDTO();
        EnderecoDTO endereco = criarEnderecoDTO();
        LocalDateTime agora = LocalDateTime.now();

        LocalDateTime dataPagamento = null;
        LocalDateTime dataEnvio = null;
        LocalDateTime dataEntrega = null;
        LocalDateTime dataCancelamento = null;
        String codigoRastreamento = null;
        String observacoes = null;

        switch (status) {
            case PAGO -> dataPagamento = agora;
            case ENVIADO -> {
                dataPagamento = agora.minusDays(1);
                dataEnvio = agora;
                codigoRastreamento = "BR123456789BR";
            }
            case ENTREGUE -> {
                dataPagamento = agora.minusDays(2);
                dataEnvio = agora.minusDays(1);
                dataEntrega = agora;
            }
            case CANCELADO -> {
                dataCancelamento = agora;
                observacoes = "Cancelado por admin";
            }
        }

        return new PedidoRespostaDTO(
                1L, 1L, "João Silva", "joao@email.com",
                List.of(item), endereco,
                status, new BigDecimal("599.80"), 2,
                agora, agora, dataPagamento, dataEnvio, dataEntrega, dataCancelamento, codigoRastreamento, observacoes
        );
    }

    @Nested
    @DisplayName("GET /api/admin/pedidos - Listar todos (ADMIN)")
    class ListarTodos {

        @Test
        @DisplayName("Deve retornar página de todos os pedidos")
        void deveRetornarPaginaDeTodosOsPedidos() throws Exception {
            // Given
            PedidoRespostaDTO pedido = criarPedidoRespostaDTO(StatusPedido.PENDENTE);
            Page<PedidoRespostaDTO> page = new PageImpl<>(List.of(pedido), PageRequest.of(0, 20), 1);

            when(pedidoService.listarTodosPaginado(any())).thenReturn(page);

            // When & Then
            mockMvc.perform(get(ADMIN_PEDIDOS_URL)
                            .principal(() -> "admin@email.com")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content[0].id").value(1))
                    .andExpect(jsonPath("$.totalElements").value(1));
        }

        @Test
        @DisplayName("Deve aplicar paginação customizada")
        void deveAplicarPaginacaoCustomizada() throws Exception {
            // Given
            PedidoRespostaDTO pedido = criarPedidoRespostaDTO(StatusPedido.PENDENTE);
            Page<PedidoRespostaDTO> page = new PageImpl<>(List.of(pedido), PageRequest.of(1, 10), 15);

            when(pedidoService.listarTodosPaginado(any())).thenReturn(page);

            // When & Then
            mockMvc.perform(get(ADMIN_PEDIDOS_URL)
                            .principal(() -> "admin@email.com")
                            .param("page", "1")
                            .param("size", "10")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.number").value(1))
                    .andExpect(jsonPath("$.size").value(10));
        }
    }

    @Nested
    @DisplayName("GET /api/admin/pedidos/por-status - Listar por status (ADMIN)")
    class ListarPorStatus {

        @Test
        @DisplayName("Deve retornar pedidos filtrados por status")
        void deveRetornarPedidosFiltradosPorStatus() throws Exception {
            // Given
            PedidoRespostaDTO pedido = criarPedidoRespostaDTO(StatusPedido.PENDENTE);
            when(pedidoService.listarPorStatus(List.of(StatusPedido.PENDENTE, StatusPedido.PAGO)))
                    .thenReturn(List.of(pedido));

            // When & Then
            mockMvc.perform(get(ADMIN_PEDIDOS_URL + "/por-status")
                            .principal(() -> "admin@email.com")
                            .param("statuses", "PENDENTE,PAGO")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].id").value(1))
                    .andExpect(jsonPath("$[0].status").value("PENDENTE"));
        }
    }

    @Nested
    @DisplayName("GET /api/admin/pedidos/{pedidoId} - Buscar por ID (ADMIN)")
    class BuscarPorId {

        @Test
        @DisplayName("Deve retornar pedido quando encontrado")
        void deveRetornarPedidoQuandoEncontrado() throws Exception {
            // Given
            PedidoRespostaDTO pedido = criarPedidoRespostaDTO(StatusPedido.PENDENTE);
            when(pedidoService.buscarPorIdAdmin(1L)).thenReturn(pedido);

            // When & Then
            mockMvc.perform(get(ADMIN_PEDIDOS_URL + "/1")
                            .principal(() -> "admin@email.com")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.status").value("PENDENTE"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando pedido não encontrado")
        void deveRetornar404QuandoPedidoNaoEncontrado() throws Exception {
            // Given
            when(pedidoService.buscarPorIdAdmin(999L))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Pedido não encontrado: 999"));

            // When & Then
            mockMvc.perform(get(ADMIN_PEDIDOS_URL + "/999")
                            .principal(() -> "admin@email.com")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("PUT /api/admin/pedidos/{pedidoId}/status - Atualizar status (ADMIN)")
    class AtualizarStatus {

        @Test
        @DisplayName("Deve atualizar PENDENTE -> PAGO")
        void deveAtualizarPendenteParaPago() throws Exception {
            // Given
            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.PAGO, null, null);
            PedidoRespostaDTO pedidoAtualizado = criarPedidoRespostaDTO(StatusPedido.PAGO);

            when(pedidoService.atualizarStatus(eq(1L), any(PedidoAtualizacaoStatusDTO.class)))
                    .thenReturn(pedidoAtualizado);

            // When & Then
            mockMvc.perform(put(ADMIN_PEDIDOS_URL + "/1/status")
                            .principal(() -> "admin@email.com")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("PAGO"))
                    .andExpect(jsonPath("$.dataPagamento").exists());

            verify(pedidoService).atualizarStatus(eq(1L), any(PedidoAtualizacaoStatusDTO.class));
        }

        @Test
        @DisplayName("Deve atualizar PAGO -> ENVIADO com código de rastreamento")
        void deveAtualizarPagoParaEnviadoComRastreamento() throws Exception {
            // Given
            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.ENVIADO, "BR123456789BR", null);
            PedidoRespostaDTO pedidoAtualizado = criarPedidoRespostaDTO(StatusPedido.ENVIADO);

            when(pedidoService.atualizarStatus(eq(1L), any(PedidoAtualizacaoStatusDTO.class)))
                    .thenReturn(pedidoAtualizado);

            // When & Then
            mockMvc.perform(put(ADMIN_PEDIDOS_URL + "/1/status")
                            .principal(() -> "admin@email.com")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("ENVIADO"))
                    .andExpect(jsonPath("$.codigoRastreamento").value("BR123456789BR"));
        }

        @Test
        @DisplayName("Deve atualizar ENVIADO -> ENTREGUE")
        void deveAtualizarEnviadoParaEntregue() throws Exception {
            // Given
            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.ENTREGUE, null, null);
            PedidoRespostaDTO pedidoAtualizado = criarPedidoRespostaDTO(StatusPedido.ENTREGUE);

            when(pedidoService.atualizarStatus(eq(1L), any(PedidoAtualizacaoStatusDTO.class)))
                    .thenReturn(pedidoAtualizado);

            // When & Then
            mockMvc.perform(put(ADMIN_PEDIDOS_URL + "/1/status")
                            .principal(() -> "admin@email.com")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("ENTREGUE"))
                    .andExpect(jsonPath("$.dataEntrega").exists());
        }

        @Test
        @DisplayName("Deve cancelar pedido pelo admin")
        void deveCancelarPedidoPeloAdmin() throws Exception {
            // Given
            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.CANCELADO, null, "Cancelado por admin");
            PedidoRespostaDTO pedidoAtualizado = criarPedidoRespostaDTO(StatusPedido.CANCELADO);

            when(pedidoService.atualizarStatus(eq(1L), any(PedidoAtualizacaoStatusDTO.class)))
                    .thenReturn(pedidoAtualizado);

            // When & Then
            mockMvc.perform(put(ADMIN_PEDIDOS_URL + "/1/status")
                            .principal(() -> "admin@email.com")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CANCELADO"))
                    .andExpect(jsonPath("$.observacoes").value("Cancelado por admin"));
        }

        @Test
        @DisplayName("Deve retornar 422 para transição inválida PENDENTE -> ENVIADO")
        void deveRetornar422ParaTransicaoInvalida() throws Exception {
            // Given
            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.ENVIADO, null, null);
            when(pedidoService.atualizarStatus(eq(1L), any(PedidoAtualizacaoStatusDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException("Transição de status inválida: PENDENTE -> ENVIADO"));

            // When & Then
            mockMvc.perform(put(ADMIN_PEDIDOS_URL + "/1/status")
                            .principal(() -> "admin@email.com")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensagem").value("Transição de status inválida: PENDENTE -> ENVIADO"));
        }

        @Test
        @DisplayName("Deve retornar 422 ao tentar alterar pedido ENTREGUE")
        void deveRetornar422AoTentarAlterarPedidoEntregue() throws Exception {
            // Given
            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.CANCELADO, null, null);
            when(pedidoService.atualizarStatus(eq(1L), any(PedidoAtualizacaoStatusDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException("Não é possível alterar status de pedido Entregue ao cliente"));

            // When & Then
            mockMvc.perform(put(ADMIN_PEDIDOS_URL + "/1/status")
                            .principal(() -> "admin@email.com")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensagem").value("Não é possível alterar status de pedido Entregue ao cliente"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando pedido não encontrado")
        void deveRetornar404QuandoPedidoNaoEncontrado() throws Exception {
            // Given
            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.PAGO, null, null);
            when(pedidoService.atualizarStatus(eq(999L), any(PedidoAtualizacaoStatusDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Pedido não encontrado: 999"));

            // When & Then
            mockMvc.perform(put(ADMIN_PEDIDOS_URL + "/999/status")
                            .principal(() -> "admin@email.com")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Deve retornar 400 quando dados inválidos")
        void deveRetornar400QuandoDadosInvalidos() throws Exception {
            // Given - JSON sem status obrigatório
            String jsonInvalido = """
                    {
                        "codigoRastreamento": "BR123456789BR"
                    }
                    """;

            // When & Then
            mockMvc.perform(put(ADMIN_PEDIDOS_URL + "/1/status")
                            .principal(() -> "admin@email.com")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
        }
    }
}