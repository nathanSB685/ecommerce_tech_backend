package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.config.TestSecurityConfig;
import br.com.nathan.ecommerce_tech_java.dtos.ProdutoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.GlobalExceptionHandler;
import br.com.nathan.ecommerce_tech_java.models.CategoriaProduto;
import br.com.nathan.ecommerce_tech_java.models.Produto;
import br.com.nathan.ecommerce_tech_java.services.ProdutoService;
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
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = ProdutoController.class,
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.JwtAuthFilter.class),
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = br.com.nathan.ecommerce_tech_java.config.SecurityConfig.class)
    }
)
@Import({TestSecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("webmvctest")
@DisplayName("Testes do ProdutoController")
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private ProdutoService produtoService;

    private static final String PRODUTOS_URL = "/api/produtos";

    private Produto criarProdutoExemplo() {
        Produto produto = new Produto();
        produto.setId(1L);
        produto.setNome("Mouse Gamer");
        produto.setMarca("Logitech");
        produto.setDescricao("Mouse óptico RGB");
        produto.setPreco(new BigDecimal("299.90"));
        produto.setQuantidadeEstoque(10);
        produto.setImagemUrl("https://exemplo.com/mouse.jpg");
        produto.setCategoria(CategoriaProduto.PERIFERICOS);
        return produto;
    }

    private ProdutoRegistroDTO criarProdutoRegistroDTO() {
        return new ProdutoRegistroDTO(
                "Mouse Gamer",
                "Logitech",
                "Mouse óptico RGB",
                new BigDecimal("299.90"),
                10,
                "https://exemplo.com/mouse.jpg",
                CategoriaProduto.PERIFERICOS
        );
    }

    @Nested
    @DisplayName("GET /api/produtos - Listar com filtros")
    class ListarProdutos {

        @Test
        @DisplayName("Deve retornar página de produtos sem filtros")
        void deveRetornarPaginaDeProdutosSemFiltros() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(0, 20, Sort.by("nome")), 1);

            when(produtoService.listarComFiltros(
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of(false)),
                    any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content[0].id").value(1))
                    .andExpect(jsonPath("$.content[0].nome").value("Mouse Gamer"))
                    .andExpect(jsonPath("$.content[0].marca").value("Logitech"))
                    .andExpect(jsonPath("$.content[0].preco").value(299.90))
                    .andExpect(jsonPath("$.content[0].quantidadeEstoque").value(10))
                    .andExpect(jsonPath("$.content[0].categoria").value("PERIFERICOS"))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.number").value(0))
                    .andExpect(jsonPath("$.size").value(20));
        }

        @Test
        @DisplayName("Deve filtrar por categoria")
        void deveFiltrarPorCategoria() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(0, 20, Sort.by("nome")), 1);

            when(produtoService.listarComFiltros(
                    eq(Optional.of(CategoriaProduto.PERIFERICOS)),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of(false)),
                    any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .param("categoria", "PERIFERICOS")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].categoria").value("PERIFERICOS"));

            verify(produtoService).listarComFiltros(
                    eq(Optional.of(CategoriaProduto.PERIFERICOS)),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of(false)),
                    any(Pageable.class));
        }

        @Test
        @DisplayName("Deve filtrar por nome (busca parcial)")
        void deveFiltrarPorNome() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(0, 20, Sort.by("nome")), 1);

            when(produtoService.listarComFiltros(
                    eq(Optional.empty()),
                    eq(Optional.of("mouse")),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of(false)),
                    any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .param("nome", "mouse")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());

            verify(produtoService).listarComFiltros(
                    eq(Optional.empty()),
                    eq(Optional.of("mouse")),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of(false)),
                    any(Pageable.class));
        }

        @Test
        @DisplayName("Deve filtrar por marca")
        void deveFiltrarPorMarca() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(0, 20, Sort.by("nome")), 1);

            when(produtoService.listarComFiltros(
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of("logitech")),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of(false)),
                    any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .param("marca", "logitech")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Deve filtrar por faixa de preço")
        void deveFiltrarPorFaixaDePreco() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(0, 20, Sort.by("nome")), 1);

            when(produtoService.listarComFiltros(
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of(new BigDecimal("100.00"))),
                    eq(Optional.of(new BigDecimal("500.00"))),
                    eq(Optional.of(false)),
                    any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .param("precoMin", "100.00")
                            .param("precoMax", "500.00")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Deve filtrar apenas com estoque")
        void deveFiltrarApenasComEstoque() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(0, 20, Sort.by("nome")), 1);

            when(produtoService.listarComFiltros(
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.empty()),
                    eq(Optional.of(true)),
                    any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .param("apenasComEstoque", "true")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Deve aplicar paginação customizada")
        void deveAplicarPaginacaoCustomizada() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(1, 5, Sort.by("nome")), 10);

            when(produtoService.listarComFiltros(
                    any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .param("page", "1")
                            .param("size", "5")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.number").value(1))
                    .andExpect(jsonPath("$.size").value(5));
        }

        @Test
        @DisplayName("Deve aplicar ordenação customizada")
        void deveAplicarOrdenacaoCustomizada() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(0, 20, Sort.by(Sort.Order.desc("preco"))), 1);

            when(produtoService.listarComFiltros(
                    any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .param("sort", "preco,desc")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Deve combinar múltiplos filtros")
        void deveCombinarMultiplosFiltros() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            Page<Produto> page = new PageImpl<>(List.of(produto), PageRequest.of(0, 20, Sort.by("nome")), 1);

            when(produtoService.listarComFiltros(
                    eq(Optional.of(CategoriaProduto.PERIFERICOS)),
                    eq(Optional.of("mouse")),
                    eq(Optional.of("logitech")),
                    eq(Optional.of(new BigDecimal("100.00"))),
                    eq(Optional.of(new BigDecimal("500.00"))),
                    eq(Optional.of(true)),
                    any(Pageable.class)))
                    .thenReturn(page);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL)
                            .param("categoria", "PERIFERICOS")
                            .param("nome", "mouse")
                            .param("marca", "logitech")
                            .param("precoMin", "100.00")
                            .param("precoMax", "500.00")
                            .param("apenasComEstoque", "true")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("GET /api/produtos/{id} - Buscar por ID")
    class BuscarPorId {

        @Test
        @DisplayName("Deve retornar produto quando encontrado")
        void deveRetornarProdutoQuandoEncontrado() throws Exception {
            // Given
            Produto produto = criarProdutoExemplo();
            when(produtoService.buscarPorId(1L)).thenReturn(produto);

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL + "/1")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.nome").value("Mouse Gamer"))
                    .andExpect(jsonPath("$.marca").value("Logitech"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando produto não encontrado")
        void deveRetornar404QuandoProdutoNaoEncontrado() throws Exception {
            // Given
            when(produtoService.buscarPorId(999L))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Produto não encontrado: 999"));

            // When & Then
            mockMvc.perform(get(PRODUTOS_URL + "/999")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Produto não encontrado: 999"));
        }
    }

    @Nested
    @DisplayName("POST /api/produtos - Cadastrar (ADMIN)")
    class CadastrarProduto {

        @Test
        @DisplayName("Deve cadastrar produto com sucesso")
        void deveCadastrarProdutoComSucesso() throws Exception {
            // Given
            ProdutoRegistroDTO dto = criarProdutoRegistroDTO();
            Produto produtoSalvo = criarProdutoExemplo();

            when(produtoService.cadastrarProduto(any(ProdutoRegistroDTO.class))).thenReturn(produtoSalvo);

            // When & Then
            mockMvc.perform(post(PRODUTOS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.nome").value("Mouse Gamer"));

            verify(produtoService).cadastrarProduto(any(ProdutoRegistroDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 400 quando dados inválidos")
        void deveRetornar400QuandoDadosInvalidos() throws Exception {
            // Given - JSON sem nome obrigatório
            String jsonInvalido = """
                    {
                        "marca": "Logitech",
                        "preco": 299.90,
                        "quantidadeEstoque": 10,
                        "categoria": "PERIFERICOS"
                    }
                    """;

            // When & Then
            mockMvc.perform(post(PRODUTOS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
        }
    }

    @Nested
    @DisplayName("PUT /api/produtos/{id} - Atualizar (ADMIN)")
    class AtualizarProduto {

        @Test
        @DisplayName("Deve atualizar produto com sucesso")
        void deveAtualizarProdutoComSucesso() throws Exception {
            // Given
            ProdutoRegistroDTO dto = criarProdutoRegistroDTO();
            Produto produtoAtualizado = criarProdutoExemplo();
            produtoAtualizado.setNome("Mouse Gamer Pro");

            when(produtoService.atualizar(eq(1L), any(ProdutoRegistroDTO.class))).thenReturn(produtoAtualizado);

            // When & Then
            mockMvc.perform(put(PRODUTOS_URL + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nome").value("Mouse Gamer Pro"));
        }

        @Test
        @DisplayName("Deve retornar 404 quando produto não existe")
        void deveRetornar404QuandoProdutoNaoExiste() throws Exception {
            // Given
            ProdutoRegistroDTO dto = criarProdutoRegistroDTO();
            when(produtoService.atualizar(eq(999L), any(ProdutoRegistroDTO.class)))
                    .thenThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Produto não encontrado: 999"));

            // When & Then
            mockMvc.perform(put(PRODUTOS_URL + "/999")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Produto não encontrado: 999"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/produtos/{id} - Excluir (ADMIN)")
    class DeletarProduto {

        @Test
        @DisplayName("Deve excluir produto com sucesso")
        void deveExcluirProdutoComSucesso() throws Exception {
            // Given
            doNothing().when(produtoService).deletar(1L);

            // When & Then
            mockMvc.perform(delete(PRODUTOS_URL + "/1"))
                    .andExpect(status().isNoContent());

            verify(produtoService).deletar(1L);
        }

        @Test
        @DisplayName("Deve retornar 404 quando produto não existe")
        void deveRetornar404QuandoProdutoNaoExiste() throws Exception {
            // Given
            doThrow(new br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException("Produto não encontrado: 999"))
                    .when(produtoService).deletar(999L);

            // When & Then
            mockMvc.perform(delete(PRODUTOS_URL + "/999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensagem").value("Produto não encontrado: 999"));
        }
    }
}