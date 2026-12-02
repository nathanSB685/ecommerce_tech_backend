package br.com.nathan.ecommerce_tech_java.services;

import br.com.nathan.ecommerce_tech_java.dtos.ItemPedidoDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoAtualizacaoStatusDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException;
import br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException;
import br.com.nathan.ecommerce_tech_java.models.Carrinho;
import br.com.nathan.ecommerce_tech_java.models.Endereco;
import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;
import br.com.nathan.ecommerce_tech_java.models.ItemCarrinho;
import br.com.nathan.ecommerce_tech_java.models.ItemPedido;
import br.com.nathan.ecommerce_tech_java.models.Pedido;
import br.com.nathan.ecommerce_tech_java.models.Produto;
import br.com.nathan.ecommerce_tech_java.models.StatusPedido;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.repositories.CarrinhoRepository;
import br.com.nathan.ecommerce_tech_java.repositories.EnderecoEntregaRepository;
import br.com.nathan.ecommerce_tech_java.repositories.PedidoRepository;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do PedidoService")
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CarrinhoRepository carrinhoRepository;

    @Mock
    private EnderecoEntregaRepository enderecoEntregaRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private PedidoService pedidoService;

    private Usuario usuario;
    private Produto produto;
    private Carrinho carrinho;
    private ItemCarrinho itemCarrinho;
    private EnderecoEntrega enderecoEntrega;
    private Endereco endereco;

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

        endereco = new Endereco();
        endereco.setLogradouro("Rua das Flores");
        endereco.setNumero("123");
        endereco.setBairro("Centro");
        endereco.setCidade("São Paulo");
        endereco.setEstado("SP");
        endereco.setCep("01000-000");

        enderecoEntrega = new EnderecoEntrega();
        enderecoEntrega.setId(100L);
        enderecoEntrega.setUsuario(usuario);
        enderecoEntrega.setEndereco(endereco);
        enderecoEntrega.setPrincipal(true);

        carrinho = new Carrinho();
        carrinho.setId(1000L);
        carrinho.setUsuario(usuario);

        itemCarrinho = new ItemCarrinho();
        itemCarrinho.setId(10000L);
        itemCarrinho.setCarrinho(carrinho);
        itemCarrinho.setProduto(produto);
        itemCarrinho.setQuantidade(2);
        itemCarrinho.setPrecoUnitario(new BigDecimal("299.90"));
        carrinho.adicionarItem(itemCarrinho);
    }

    @Nested
    @DisplayName("Criar pedido")
    class CriarPedido {

        @Test
        @DisplayName("Deve criar pedido com sucesso a partir do carrinho")
        void deveCriarPedidoComSucesso() {
            PedidoRegistroDTO dto = new PedidoRegistroDTO(100L);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(enderecoEntregaRepository.findByIdAndUsuarioId(100L, 1L)).thenReturn(Optional.of(enderecoEntrega));
            when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
            when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
                Pedido p = inv.getArgument(0);
                p.setId(5000L);
                p.setDataCriacao(LocalDateTime.now());
                // Configura IDs nos itens
                if (p.getItens() != null) {
                    for (int i = 0; i < p.getItens().size(); i++) {
                        p.getItens().get(i).setId(50000L + i);
                    }
                }
                return p;
            });
            when(carrinhoRepository.save(any(Carrinho.class))).thenReturn(carrinho);

            PedidoRespostaDTO resultado = pedidoService.criarPedido("joao@email.com", dto);

            assertThat(resultado).isNotNull();
            assertThat(resultado.id()).isEqualTo(5000L);
            assertThat(resultado.status()).isEqualTo(StatusPedido.PENDENTE);
            assertThat(resultado.total()).isEqualByComparingTo("599.80");
            assertThat(resultado.itens()).hasSize(1);
            assertThat(resultado.enderecoEntrega()).isNotNull();
            assertThat(resultado.enderecoEntrega().logradouro()).isEqualTo("Rua das Flores");

            // Verifica que estoque foi baixado
            verify(produtoRepository).save(argThat(p -> p.getQuantidadeEstoque() == 8));
            // Verifica que carrinho foi limpo
            verify(carrinhoRepository).save(argThat(c -> c.getItens().isEmpty()));
        }

        @Test
        @DisplayName("Deve lançar exceção se carrinho vazio")
        void deveLancarExcecaoSeCarrinhoVazio() {
            Carrinho carrinhoVazio = new Carrinho();
            carrinhoVazio.setId(1000L);
            carrinhoVazio.setUsuario(usuario);

            PedidoRegistroDTO dto = new PedidoRegistroDTO(100L);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinhoVazio));

            assertThatThrownBy(() -> pedidoService.criarPedido("joao@email.com", dto))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessage("Carrinho vazio. Adicione itens antes de finalizar o pedido.");
        }

        @Test
        @DisplayName("Deve lançar exceção se endereço não pertence ao usuário")
        void deveLancarExcecaoSeEnderecoNaoPertenceAoUsuario() {
            PedidoRegistroDTO dto = new PedidoRegistroDTO(999L); // ID inexistente

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(enderecoEntregaRepository.findByIdAndUsuarioId(999L, 1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> pedidoService.criarPedido("joao@email.com", dto))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Endereço de entrega não encontrado: 999");
        }

        @Test
        @DisplayName("Deve lançar exceção se estoque insuficiente no momento do pedido")
        void deveLancarExcecaoSeEstoqueInsuficiente() {
            produto.setQuantidadeEstoque(1); // Carrinho tem 2
            carrinho.getItens().get(0).setQuantidade(2);

            PedidoRegistroDTO dto = new PedidoRegistroDTO(100L);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(carrinhoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(Optional.of(carrinho));
            when(enderecoEntregaRepository.findByIdAndUsuarioId(100L, 1L)).thenReturn(Optional.of(enderecoEntrega));

            assertThatThrownBy(() -> pedidoService.criarPedido("joao@email.com", dto))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("Estoque insuficiente");
        }
    }

    @Nested
    @DisplayName("Listar meus pedidos")
    class ListarMeusPedidos {

        @Test
        @DisplayName("Deve retornar lista de pedidos do usuário")
        void deveRetornarListaDePedidos() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.PENDENTE);
            pedido.setTotal(new BigDecimal("599.80"));
            pedido.setDataCriacao(LocalDateTime.now());

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(pedidoRepository.findByUsuarioIdWithItensAndProdutos(1L)).thenReturn(List.of(pedido));

            List<PedidoRespostaDTO> resultado = pedidoService.listarMeusPedidos("joao@email.com");

            assertThat(resultado).hasSize(1);
            assertThat(resultado.get(0).id()).isEqualTo(5000L);
        }
    }

    @Nested
    @DisplayName("Buscar meu pedido por ID")
    class BuscarMeuPedidoPorId {

        @Test
        @DisplayName("Deve retornar pedido se pertence ao usuário")
        void deveRetornarPedidoSePertenceAoUsuario() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.PENDENTE);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(pedidoRepository.existsByUsuarioIdAndId(1L, 5000L)).thenReturn(true);
            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));

            PedidoRespostaDTO resultado = pedidoService.buscarMeuPedidoPorId("joao@email.com", 5000L);

            assertThat(resultado).isNotNull();
            assertThat(resultado.id()).isEqualTo(5000L);
        }

        @Test
        @DisplayName("Deve lançar exceção se pedido não pertence ao usuário")
        void deveLancarExcecaoSePedidoNaoPertenceAoUsuario() {
            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(pedidoRepository.existsByUsuarioIdAndId(1L, 999L)).thenReturn(false);

            assertThatThrownBy(() -> pedidoService.buscarMeuPedidoPorId("joao@email.com", 999L))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Pedido não encontrado: 999");
        }
    }

    @Nested
    @DisplayName("Cancelar meu pedido")
    class CancelarMeuPedido {

        @Test
        @DisplayName("Deve cancelar pedido PENDENTE e devolver estoque")
        void deveCancelarPedidoPendenteEDevolverEstoque() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.PENDENTE);

            ItemPedido itemPedido = new ItemPedido();
            itemPedido.setId(50000L);
            itemPedido.setPedido(pedido);
            itemPedido.setProduto(produto);
            itemPedido.setQuantidade(2);
            itemPedido.setPrecoUnitario(new BigDecimal("299.90"));
            itemPedido.setProdutoNome("Mouse Gamer");
            pedido.adicionarItem(itemPedido);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));
            when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
            when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

            pedidoService.cancelarMeuPedido("joao@email.com", 5000L);

            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            assertThat(pedido.getDataCancelamento()).isNotNull();
            // Estoque devolvido: 10 + 2 = 12
            verify(produtoRepository).save(argThat(p -> p.getQuantidadeEstoque() == 12));
        }

        @Test
        @DisplayName("Deve cancelar pedido PAGO e devolver estoque")
        void deveCancelarPedidoPagoEDevolverEstoque() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.PAGO);

            ItemPedido itemPedido = new ItemPedido();
            itemPedido.setId(50000L);
            itemPedido.setPedido(pedido);
            itemPedido.setProduto(produto);
            itemPedido.setQuantidade(2);
            itemPedido.setPrecoUnitario(new BigDecimal("299.90"));
            itemPedido.setProdutoNome("Mouse Gamer");
            pedido.adicionarItem(itemPedido);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));
            when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
            when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

            pedidoService.cancelarMeuPedido("joao@email.com", 5000L);

            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            verify(produtoRepository).save(argThat(p -> p.getQuantidadeEstoque() == 12));
        }

        @Test
        @DisplayName("Deve lançar exceção se pedido ENTREGUE não pode ser cancelado")
        void deveLancarExcecaoSePedidoEntregue() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.ENTREGUE);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));

            assertThatThrownBy(() -> pedidoService.cancelarMeuPedido("joao@email.com", 5000L))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("não pode ser cancelado");
        }

        @Test
        @DisplayName("Deve lançar exceção se pedido não pertence ao usuário")
        void deveLancarExcecaoSePedidoNaoPertenceAoUsuario() {
            Usuario outroUsuario = new Usuario();
            outroUsuario.setId(2L);

            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(outroUsuario);
            pedido.setStatus(StatusPedido.PENDENTE);

            when(usuarioRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));
            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));

            assertThatThrownBy(() -> pedidoService.cancelarMeuPedido("joao@email.com", 5000L))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Pedido não encontrado: 5000");
        }
    }

    @Nested
    @DisplayName("Admin - Atualizar status")
    class AtualizarStatusAdmin {

        @Test
        @DisplayName("Deve atualizar PENDENTE -> PAGO")
        void deveAtualizarPendenteParaPago() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.PENDENTE);

            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.PAGO, null, null);

            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));
            when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

            PedidoRespostaDTO resultado = pedidoService.atualizarStatus(5000L, dto);

            assertThat(resultado.status()).isEqualTo(StatusPedido.PAGO);
            assertThat(pedido.getDataPagamento()).isNotNull();
        }

        @Test
        @DisplayName("Deve atualizar PAGO -> ENVIADO com código de rastreamento")
        void deveAtualizarPagoParaEnviadoComRastreamento() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.PAGO);
            pedido.setDataPagamento(LocalDateTime.now().minusDays(1));

            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.ENVIADO, "BR123456789BR", null);

            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));
            when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

            PedidoRespostaDTO resultado = pedidoService.atualizarStatus(5000L, dto);

            assertThat(resultado.status()).isEqualTo(StatusPedido.ENVIADO);
            assertThat(pedido.getDataEnvio()).isNotNull();
            assertThat(pedido.getCodigoRastreamento()).isEqualTo("BR123456789BR");
        }

        @Test
        @DisplayName("Deve atualizar ENVIADO -> ENTREGUE")
        void deveAtualizarEnviadoParaEntregue() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.ENVIADO);
            pedido.setDataEnvio(LocalDateTime.now().minusDays(2));

            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.ENTREGUE, null, null);

            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));
            when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

            PedidoRespostaDTO resultado = pedidoService.atualizarStatus(5000L, dto);

            assertThat(resultado.status()).isEqualTo(StatusPedido.ENTREGUE);
            assertThat(pedido.getDataEntrega()).isNotNull();
        }

        @Test
        @DisplayName("Deve cancelar pelo admin e devolver estoque")
        void deveCancelarPeloAdminEDevolverEstoque() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.PAGO);

            ItemPedido itemPedido = new ItemPedido();
            itemPedido.setId(50000L);
            itemPedido.setPedido(pedido);
            itemPedido.setProduto(produto);
            itemPedido.setQuantidade(2);
            itemPedido.setPrecoUnitario(new BigDecimal("299.90"));
            itemPedido.setProdutoNome("Mouse Gamer");
            pedido.adicionarItem(itemPedido);

            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.CANCELADO, null, "Cancelado por admin");

            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));
            when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
            when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

            PedidoRespostaDTO resultado = pedidoService.atualizarStatus(5000L, dto);

            assertThat(resultado.status()).isEqualTo(StatusPedido.CANCELADO);
            assertThat(pedido.getDataCancelamento()).isNotNull();
            assertThat(pedido.getObservacoes()).isEqualTo("Cancelado por admin");
            verify(produtoRepository).save(argThat(p -> p.getQuantidadeEstoque() == 12));
        }

        @Test
        @DisplayName("Deve lançar exceção para transição inválida PENDENTE -> ENVIADO")
        void deveLancarExcecaoParaTransicaoInvalida() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.PENDENTE);

            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.ENVIADO, null, null);

            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));

            assertThatThrownBy(() -> pedidoService.atualizarStatus(5000L, dto))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("Transição de status inválida");
        }

        @Test
        @DisplayName("Deve lançar exceção se tentar alterar pedido ENTREGUE")
        void deveLancarExcecaoSePedidoEntregue() {
            Pedido pedido = new Pedido();
            pedido.setId(5000L);
            pedido.setUsuario(usuario);
            pedido.setStatus(StatusPedido.ENTREGUE);

            PedidoAtualizacaoStatusDTO dto = new PedidoAtualizacaoStatusDTO(StatusPedido.CANCELADO, null, null);

            when(pedidoRepository.findByIdWithItensAndProdutos(5000L)).thenReturn(Optional.of(pedido));

            assertThatThrownBy(() -> pedidoService.atualizarStatus(5000L, dto))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("Não é possível alterar status");
        }
    }
}