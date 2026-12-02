package br.com.nathan.ecommerce_tech_java.services;

import br.com.nathan.ecommerce_tech_java.dtos.ItemPedidoDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoAtualizacaoStatusDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException;
import br.com.nathan.ecommerce_tech_java.exceptions.RegraNegocioException;
import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final CarrinhoRepository carrinhoRepository;
    private final EnderecoEntregaRepository enderecoEntregaRepository;
    private final ProdutoRepository produtoRepository;
    private final UsuarioRepository usuarioRepository;

    public PedidoService(PedidoRepository pedidoRepository,
                         CarrinhoRepository carrinhoRepository,
                         EnderecoEntregaRepository enderecoEntregaRepository,
                         ProdutoRepository produtoRepository,
                         UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.carrinhoRepository = carrinhoRepository;
        this.enderecoEntregaRepository = enderecoEntregaRepository;
        this.produtoRepository = produtoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ==================== USUÁRIO (próprios pedidos) ====================

    @Transactional
    public PedidoRespostaDTO criarPedido(String emailUsuario, PedidoRegistroDTO dto) {
        Usuario usuario = buscarUsuario(emailUsuario);

        // Obtém carrinho com itens e produtos
        var carrinhoOpt = carrinhoRepository.findByUsuarioIdWithItensAndProdutos(usuario.getId());
        if (carrinhoOpt.isEmpty() || carrinhoOpt.get().isVazio()) {
            throw new RegraNegocioException("Carrinho vazio. Adicione itens antes de finalizar o pedido.");
        }
        var carrinho = carrinhoOpt.get();

        // Valida endereço de entrega (deve pertencer ao usuário)
        EnderecoEntrega enderecoEntrega = enderecoEntregaRepository.findByIdAndUsuarioId(dto.enderecoEntregaId(), usuario.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Endereço de entrega não encontrado: " + dto.enderecoEntregaId()));

        // Revalida estoque de todos os itens
        for (var itemCarrinho : carrinho.getItens()) {
            validarEstoque(itemCarrinho.getProduto(), itemCarrinho.getQuantidade());
        }

        // Cria pedido
        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setEnderecoEntrega(copiarEndereco(enderecoEntrega.getEndereco()));
        pedido.setStatus(StatusPedido.PENDENTE);

        BigDecimal total = BigDecimal.ZERO;

        // Cria itens do pedido (snapshots)
        for (var itemCarrinho : carrinho.getItens()) {
            Produto produto = itemCarrinho.getProduto();

            ItemPedido itemPedido = new ItemPedido();
            itemPedido.setPedido(pedido);
            itemPedido.setProduto(produto);
            itemPedido.setQuantidade(itemCarrinho.getQuantidade());
            itemPedido.setPrecoUnitario(itemCarrinho.getPrecoUnitario()); // Snapshot do preço do carrinho
            itemPedido.setProdutoNome(produto.getNome()); // Snapshot do nome

            pedido.adicionarItem(itemPedido);
            total = total.add(itemPedido.getSubtotal());

            // Baixa estoque
            produto.setQuantidadeEstoque(produto.getQuantidadeEstoque() - itemCarrinho.getQuantidade());
            produtoRepository.save(produto);
        }

        pedido.setTotal(total);
        Pedido pedidoSalvo = pedidoRepository.save(pedido);

        // Limpa carrinho
        carrinho.getItens().clear();
        carrinhoRepository.save(carrinho);

        return PedidoRespostaDTO.from(pedidoSalvo);
    }

    @Transactional(readOnly = true)
    public List<PedidoRespostaDTO> listarMeusPedidos(String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        List<Pedido> pedidos = pedidoRepository.findByUsuarioIdWithItensAndProdutos(usuario.getId());
        return pedidos.stream().map(PedidoRespostaDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public Page<PedidoRespostaDTO> listarMeusPedidosPaginado(String emailUsuario, Pageable pageable) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Page<Pedido> pedidos = pedidoRepository.findByUsuarioId(usuario.getId(), pageable);
        return pedidos.map(PedidoRespostaDTO::from);
    }

    @Transactional(readOnly = true)
    public PedidoRespostaDTO buscarMeuPedidoPorId(String emailUsuario, Long pedidoId) {
        Usuario usuario = buscarUsuario(emailUsuario);

        if (!pedidoRepository.existsByUsuarioIdAndId(usuario.getId(), pedidoId)) {
            throw new RecursoNaoEncontradoException("Pedido não encontrado: " + pedidoId);
        }

        Pedido pedido = pedidoRepository.findByIdWithItensAndProdutos(pedidoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado: " + pedidoId));

        return PedidoRespostaDTO.from(pedido);
    }

    @Transactional
    public void cancelarMeuPedido(String emailUsuario, Long pedidoId) {
        Usuario usuario = buscarUsuario(emailUsuario);

        Pedido pedido = pedidoRepository.findByIdWithItensAndProdutos(pedidoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado: " + pedidoId));

        if (!pedido.getUsuario().getId().equals(usuario.getId())) {
            throw new RecursoNaoEncontradoException("Pedido não encontrado: " + pedidoId);
        }

        if (!pedido.podeSerCancelado()) {
            throw new RegraNegocioException("Pedido não pode ser cancelado. Status atual: " + pedido.getStatus());
        }

        // Devolve estoque
        for (ItemPedido item : pedido.getItens()) {
            Produto produto = item.getProduto();
            produto.setQuantidadeEstoque(produto.getQuantidadeEstoque() + item.getQuantidade());
            produtoRepository.save(produto);
        }

        pedido.setStatus(StatusPedido.CANCELADO);
        pedido.setDataCancelamento(LocalDateTime.now());
        pedidoRepository.save(pedido);
    }

    // ==================== ADMIN ====================

    @Transactional(readOnly = true)
    public Page<PedidoRespostaDTO> listarTodosPaginado(Pageable pageable) {
        Page<Pedido> pedidos = pedidoRepository.findAll(pageable);
        return pedidos.map(PedidoRespostaDTO::from);
    }

    @Transactional(readOnly = true)
    public List<PedidoRespostaDTO> listarPorStatus(List<StatusPedido> statuses) {
        List<Pedido> pedidos = pedidoRepository.findByStatusIn(statuses);
        return pedidos.stream().map(PedidoRespostaDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public PedidoRespostaDTO buscarPorIdAdmin(Long pedidoId) {
        Pedido pedido = pedidoRepository.findByIdWithItensAndProdutos(pedidoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado: " + pedidoId));
        return PedidoRespostaDTO.from(pedido);
    }

    @Transactional
    public PedidoRespostaDTO atualizarStatus(Long pedidoId, PedidoAtualizacaoStatusDTO dto) {
        Pedido pedido = pedidoRepository.findByIdWithItensAndProdutos(pedidoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado: " + pedidoId));

        StatusPedido novoStatus = dto.status();
        validarTransicaoStatus(pedido.getStatus(), novoStatus);

        pedido.setStatus(novoStatus);

        // Atualiza timestamps conforme status
        LocalDateTime agora = LocalDateTime.now();
        switch (novoStatus) {
            case PAGO -> pedido.setDataPagamento(agora);
            case ENVIADO -> {
                pedido.setDataEnvio(agora);
                if (dto.codigoRastreamento() != null && !dto.codigoRastreamento().isBlank()) {
                    pedido.setCodigoRastreamento(dto.codigoRastreamento());
                }
            }
            case ENTREGUE -> pedido.setDataEntrega(agora);
            case CANCELADO -> {
                pedido.setDataCancelamento(agora);
                // Devolve estoque se cancelado admin
                for (ItemPedido item : pedido.getItens()) {
                    Produto produto = item.getProduto();
                    produto.setQuantidadeEstoque(produto.getQuantidadeEstoque() + item.getQuantidade());
                    produtoRepository.save(produto);
                }
            }
        }

        if (dto.observacoes() != null && !dto.observacoes().isBlank()) {
            pedido.setObservacoes(dto.observacoes());
        }

        return PedidoRespostaDTO.from(pedidoRepository.save(pedido));
    }

    // ==================== PRIVADOS ====================

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    private void validarEstoque(Produto produto, int quantidade) {
        if (produto.getQuantidadeEstoque() < quantidade) {
            throw new RegraNegocioException(
                    String.format("Estoque insuficiente para '%s'. Disponível: %d, Necessário: %d",
                            produto.getNome(), produto.getQuantidadeEstoque(), quantidade)
            );
        }
    }

    private void validarTransicaoStatus(StatusPedido atual, StatusPedido novo) {
        // PENDENTE -> PAGO, CANCELADO
        // PAGO -> ENVIADO, CANCELADO
        // ENVIADO -> ENTREGUE
        // ENTREGUE -> (nada)
        // CANCELADO -> (nada)

        if (atual == StatusPedido.ENTREGUE || atual == StatusPedido.CANCELADO) {
            throw new RegraNegocioException("Não é possível alterar status de pedido " + atual.getDescricao());
        }

        boolean valido = switch (atual) {
            case PENDENTE -> novo == StatusPedido.PAGO || novo == StatusPedido.CANCELADO;
            case PAGO -> novo == StatusPedido.ENVIADO || novo == StatusPedido.CANCELADO;
            case ENVIADO -> novo == StatusPedido.ENTREGUE;
            default -> false;
        };

        if (!valido) {
            throw new RegraNegocioException("Transição de status inválida: " + atual + " -> " + novo);
        }
    }

    private br.com.nathan.ecommerce_tech_java.models.Endereco copiarEndereco(br.com.nathan.ecommerce_tech_java.models.Endereco origem) {
        var destino = new br.com.nathan.ecommerce_tech_java.models.Endereco();
        destino.setLogradouro(origem.getLogradouro());
        destino.setComplemento(origem.getComplemento());
        destino.setNumero(origem.getNumero());
        destino.setBairro(origem.getBairro());
        destino.setCidade(origem.getCidade());
        destino.setEstado(origem.getEstado());
        destino.setCep(origem.getCep());
        return destino;
    }
}