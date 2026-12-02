package br.com.nathan.ecommerce_tech_java.services;

import br.com.nathan.ecommerce_tech_java.dtos.CarrinhoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoAtualizacaoDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException;
import br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException;
import br.com.nathan.ecommerce_tech_java.models.Carrinho;
import br.com.nathan.ecommerce_tech_java.models.ItemCarrinho;
import br.com.nathan.ecommerce_tech_java.models.Produto;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.repositories.CarrinhoRepository;
import br.com.nathan.ecommerce_tech_java.repositories.ItemCarrinhoRepository;
import br.com.nathan.ecommerce_tech_java.repositories.ProdutoRepository;
import br.com.nathan.ecommerce_tech_java.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do CarrinhoService")
class CarrinhoServiceTest {

    @Mock
    private CarrinhoRepository carrinhoRepository;

    @Mock
    private ItemCarrinhoRepository itemCarrinhoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CarrinhoService carrinhoService;

    private Usuario usuario;
    private Produto produto;
    private Carrinho carrinho;
    private ItemCarrinho itemCarrinho;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("joao@email.com");
        usuario.setNome("João Silva");

        produto = new Produto();
        produto.setId(10L);
        produto.setNome("Mouse Gamer");
        produto.setMarca("Logitech");
        produto.setPreco(new BigDecimal("299.90"));
        produto.setQuantidadeEstoque(10);
        produto.setCategoria(br.com.nathan.ecommerce_tech_java.models.CategoriaProduto.PERIFERICOS);

        carrinho = new Carrinho();
        carrinho.setId(100L);
        carrinho.setUsuario(usuario);

        itemCarrinho = new ItemCarrinho();
        itemCarrinho.setId(1000L);
        itemCarrinho.setCarrinho(carrinho);
        itemCarrinho.setProduto(produto);
        itemCarrinho.setQuantidade(2);
        itemCarrinho.setPrecoUnitario(new BigDecimal("299.90"));
    }

    @Nested
    @DisplayName("Obter carrinho")
    class ObterCarrinho {

        @Test
        @DisplayName("Deve retornar carrinho existente com itens")
        void deveRetornarCarrinhoExistente() {
            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));

            CarrinhoRespostaDTO resultado = carrinhoService.obterCarrinho("joao@email.com");

            assertThat(resultado).isNotNull();
            assertThat(resultado.id()).isEqualTo(100L);
            assertThat(resultado.usuarioId()).isEqualTo(1L);
            verify(carrinhoRepository).findByUsuarioIdWithItensAndProdutos(1L);
        }

        @Test
        @DisplayName("Deve criar carrinho vazio se não existir")
        void deveCriarCarrinhoVazioSeNaoExistir() {
            Carrinho novoCarrinho = new Carrinho();
            novoCarrinho.setId(200L);
            novoCarrinho.setUsuario(usuario);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.empty());
            when(carrinhoRepository.save(any(Carrinho.class))).thenReturn(novoCarrinho);

            CarrinhoRespostaDTO resultado = carrinhoService.obterCarrinho("joao@email.com");

            assertThat(resultado).isNotNull();
            assertThat(resultado.id()).isEqualTo(200L);
            assertThat(resultado.vazio()).isTrue();
            assertThat(resultado.itens()).isEmpty();
            verify(carrinhoRepository).save(any(Carrinho.class));
        }

        @Test
        @DisplayName("Deve lançar exceção se usuário não encontrado")
        void deveLancarExcecaoSeUsuarioNaoEncontrado() {
            when(usuarioRepository.findByEmail("naoexiste@email.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> carrinhoService.obterCarrinho("naoexiste@email.com"))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Usuário não encontrado");
        }
    }

    @Nested
    @DisplayName("Adicionar item ao carrinho")
    class AdicionarItem {

        @Test
        @DisplayName("Deve adicionar novo item ao carrinho vazio")
        void deveAdicionarNovoItemAoCarrinhoVazio() {
            ItemCarrinhoRegistroDTO dto = new ItemCarrinhoRegistroDTO(10L, 2);
            ItemCarrinho itemSalvo = new ItemCarrinho();
            itemSalvo.setId(1000L);
            itemSalvo.setCarrinho(carrinho);
            itemSalvo.setProduto(produto);
            itemSalvo.setQuantidade(2);
            itemSalvo.setPrecoUnitario(new BigDecimal("299.90"));

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(produtoRepository.findById(10L)).thenReturn(Optional.of(produto));
            when(itemCarrinhoRepository.findByCarrinhoIdAndProdutoId(100L, 10L)).thenReturn(Optional.empty());
            when(itemCarrinhoRepository.save(any(ItemCarrinho.class))).thenReturn(itemSalvo);
            when(carrinhoRepository.save(any(Carrinho.class))).thenReturn(carrinho);

            ItemCarrinhoDTO resultado = carrinhoService.adicionarItem("joao@email.com", dto);

            assertThat(resultado).isNotNull();
            assertThat(resultado.produtoId()).isEqualTo(10L);
            assertThat(resultado.quantidade()).isEqualTo(2);
            assertThat(resultado.precoUnitario()).isEqualByComparingTo("299.90");
            verify(itemCarrinhoRepository).save(any(ItemCarrinho.class));
        }

        @Test
        @DisplayName("Deve incrementar quantidade se item já existe no carrinho")
        void deveIncrementarQuantidadeSeItemJaExiste() {
            ItemCarrinhoRegistroDTO dto = new ItemCarrinhoRegistroDTO(10L, 3); // +3 = total 5
            carrinho.adicionarItem(itemCarrinho); // já tem 2

            ItemCarrinho itemAtualizado = new ItemCarrinho();
            itemAtualizado.setId(1000L);
            itemAtualizado.setCarrinho(carrinho);
            itemAtualizado.setProduto(produto);
            itemAtualizado.setQuantidade(5); // 2 + 3
            itemAtualizado.setPrecoUnitario(new BigDecimal("299.90"));

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(produtoRepository.findById(10L)).thenReturn(Optional.of(produto));
            when(itemCarrinhoRepository.findByCarrinhoIdAndProdutoId(100L, 10L)).thenReturn(Optional.of(itemCarrinho));
            when(itemCarrinhoRepository.save(any(ItemCarrinho.class))).thenReturn(itemAtualizado);
            when(carrinhoRepository.save(any(Carrinho.class))).thenReturn(carrinho);

            ItemCarrinhoDTO resultado = carrinhoService.adicionarItem("joao@email.com", dto);

            assertThat(resultado.quantidade()).isEqualTo(5);
            verify(itemCarrinhoRepository).save(any(ItemCarrinho.class));
        }

        @Test
        @DisplayName("Deve lançar exceção se estoque insuficiente")
        void deveLancarExcecaoSeEstoqueInsuficiente() {
            ItemCarrinhoRegistroDTO dto = new ItemCarrinhoRegistroDTO(10L, 15); // estoque é 10

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(produtoRepository.findById(10L)).thenReturn(Optional.of(produto));
            // carrinhoRepository.findByUsuarioIdWithItensAndProdutos não é chamado porque valida estoque antes

            assertThatThrownBy(() -> carrinhoService.adicionarItem("joao@email.com", dto))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("Estoque insuficiente");
        }

        @Test
        @DisplayName("Deve lançar exceção se produto não encontrado")
        void deveLancarExcecaoSeProdutoNaoEncontrado() {
            ItemCarrinhoRegistroDTO dto = new ItemCarrinhoRegistroDTO(999L, 1);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(produtoRepository.findById(999L)).thenReturn(Optional.empty());
            // carrinhoRepository.findByUsuarioIdWithItensAndProdutos não é chamado porque lança antes

            assertThatThrownBy(() -> carrinhoService.adicionarItem("joao@email.com", dto))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Produto não encontrado: 999");
        }
    }

    @Nested
    @DisplayName("Atualizar quantidade do item")
    class AtualizarQuantidade {

        @Test
        @DisplayName("Deve atualizar quantidade com sucesso")
        void deveAtualizarQuantidadeComSucesso() {
            ItemCarrinhoAtualizacaoDTO dto = new ItemCarrinhoAtualizacaoDTO(5);
            carrinho.adicionarItem(itemCarrinho);

            ItemCarrinho itemAtualizado = new ItemCarrinho();
            itemAtualizado.setId(1000L);
            itemAtualizado.setCarrinho(carrinho);
            itemAtualizado.setProduto(produto);
            itemAtualizado.setQuantidade(5);
            itemAtualizado.setPrecoUnitario(new BigDecimal("299.90"));

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(itemCarrinhoRepository.findById(1000L)).thenReturn(Optional.of(itemCarrinho));
            when(itemCarrinhoRepository.save(any(ItemCarrinho.class))).thenReturn(itemAtualizado);
            when(carrinhoRepository.save(any(Carrinho.class))).thenReturn(carrinho);

            ItemCarrinhoDTO resultado = carrinhoService.atualizarQuantidade("joao@email.com", 1000L, dto);

            assertThat(resultado.quantidade()).isEqualTo(5);
            verify(itemCarrinhoRepository).save(any(ItemCarrinho.class));
        }

        @Test
        @DisplayName("Deve lançar exceção se item não pertence ao carrinho do usuário")
        void deveLancarExcecaoSeItemNaoPertenceAoUsuario() {
            ItemCarrinhoAtualizacaoDTO dto = new ItemCarrinhoAtualizacaoDTO(5);
            Usuario outroUsuario = new Usuario();
            outroUsuario.setId(2L);
            Carrinho outroCarrinho = new Carrinho();
            outroCarrinho.setId(200L);
            outroCarrinho.setUsuario(outroUsuario);
            itemCarrinho.setCarrinho(outroCarrinho);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(itemCarrinhoRepository.findById(1000L)).thenReturn(Optional.of(itemCarrinho));

            assertThatThrownBy(() -> carrinhoService.atualizarQuantidade("joao@email.com", 1000L, dto))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Item do carrinho não encontrado: 1000");
        }

        @Test
        @DisplayName("Deve lançar exceção se estoque insuficiente na atualização")
        void deveLancarExcecaoSeEstoqueInsuficienteNaAtualizacao() {
            ItemCarrinhoAtualizacaoDTO dto = new ItemCarrinhoAtualizacaoDTO(15); // estoque é 10
            carrinho.adicionarItem(itemCarrinho);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(itemCarrinhoRepository.findById(1000L)).thenReturn(Optional.of(itemCarrinho));

            assertThatThrownBy(() -> carrinhoService.atualizarQuantidade("joao@email.com", 1000L, dto))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("Estoque insuficiente");
        }
    }

    @Nested
    @DisplayName("Remover item do carrinho")
    class RemoverItem {

        @Test
        @DisplayName("Deve remover item com sucesso")
        void deveRemoverItemComSucesso() {
            carrinho.adicionarItem(itemCarrinho);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(itemCarrinhoRepository.findById(1000L)).thenReturn(Optional.of(itemCarrinho));
            when(carrinhoRepository.save(any(Carrinho.class))).thenReturn(carrinho);

            carrinhoService.removerItem("joao@email.com", 1000L);

            verify(itemCarrinhoRepository).delete(itemCarrinho);
            verify(carrinhoRepository).save(carrinho);
        }

        @Test
        @DisplayName("Deve lançar exceção se item não pertence ao usuário")
        void deveLancarExcecaoSeItemNaoPertenceAoUsuario() {
            Usuario outroUsuario = new Usuario();
            outroUsuario.setId(2L);
            Carrinho outroCarrinho = new Carrinho();
            outroCarrinho.setId(200L);
            outroCarrinho.setUsuario(outroUsuario);
            itemCarrinho.setCarrinho(outroCarrinho);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(itemCarrinhoRepository.findById(1000L)).thenReturn(Optional.of(itemCarrinho));

            assertThatThrownBy(() -> carrinhoService.removerItem("joao@email.com", 1000L))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Item do carrinho não encontrado: 1000");
        }
    }

    @Nested
    @DisplayName("Limpar carrinho")
    class LimparCarrinho {

        @Test
        @DisplayName("Deve limpar todos os itens do carrinho")
        void deveLimparTodosOsItens() {
            carrinho.adicionarItem(itemCarrinho);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioId(1L)).thenReturn(Optional.of(carrinho));
            when(carrinhoRepository.save(any(Carrinho.class))).thenReturn(carrinho);

            carrinhoService.limparCarrinho("joao@email.com");

            assertThat(carrinho.getItens()).isEmpty();
            verify(carrinhoRepository).save(carrinho);
        }

        @Test
        @DisplayName("Não deve fazer nada se carrinho não existir")
        void naoDeveFazerNadaSeCarrinhoNaoExistir() {
            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioId(1L)).thenReturn(Optional.empty());

            carrinhoService.limparCarrinho("joao@email.com");

            verify(carrinhoRepository, never()).save(any());
        }
    }
}