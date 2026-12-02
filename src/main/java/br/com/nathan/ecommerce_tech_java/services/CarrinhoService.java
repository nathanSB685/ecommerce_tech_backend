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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CarrinhoService {

    private final CarrinhoRepository carrinhoRepository;
    private final ItemCarrinhoRepository itemCarrinhoRepository;
    private final ProdutoRepository produtoRepository;
    private final UsuarioRepository usuarioRepository;

    public CarrinhoService(CarrinhoRepository carrinhoRepository,
                           ItemCarrinhoRepository itemCarrinhoRepository,
                           ProdutoRepository produtoRepository,
                           UsuarioRepository usuarioRepository) {
        this.carrinhoRepository = carrinhoRepository;
        this.itemCarrinhoRepository = itemCarrinhoRepository;
        this.produtoRepository = produtoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ==================== CARRINHO ====================

    @Transactional(readOnly = true)
    public CarrinhoRespostaDTO obterCarrinho(String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Carrinho carrinho = carrinhoRepository.findByUsuarioIdWithItensAndProdutos(usuario.getId())
                .orElseGet(() -> criarCarrinhoVazio(usuario));
        return CarrinhoRespostaDTO.from(carrinho);
    }

    @Transactional
    public void limparCarrinho(String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        carrinhoRepository.findByUsuarioId(usuario.getId()).ifPresent(carrinho -> {
            carrinho.getItens().clear();
            carrinhoRepository.save(carrinho);
        });
    }

    // ==================== ITENS ====================

    @Transactional
    public ItemCarrinhoDTO adicionarItem(String emailUsuario, ItemCarrinhoRegistroDTO dto) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Produto produto = buscarProduto(dto.produtoId());

        validarEstoque(produto, dto.quantidade());

        Carrinho carrinho = carrinhoRepository.findByUsuarioIdWithItensAndProdutos(usuario.getId())
                .orElseGet(() -> criarCarrinhoVazio(usuario));

        // Verifica se o item já existe no carrinho
        Optional<ItemCarrinho> itemExistente = itemCarrinhoRepository.findByCarrinhoIdAndProdutoId(carrinho.getId(), produto.getId());

        ItemCarrinho item;
        if (itemExistente.isPresent()) {
            item = itemExistente.get();
            int novaQuantidade = item.getQuantidade() + dto.quantidade();
            validarEstoque(produto, novaQuantidade);
            item.setQuantidade(novaQuantidade);
        } else {
            item = new ItemCarrinho();
            item.setCarrinho(carrinho);
            item.setProduto(produto);
            item.setQuantidade(dto.quantidade());
            item.setPrecoUnitario(produto.getPreco()); // Snapshot do preço atual
            carrinho.adicionarItem(item);
        }

        itemCarrinhoRepository.save(item);
        carrinhoRepository.save(carrinho);

        return ItemCarrinhoDTO.from(item);
    }

    @Transactional
    public ItemCarrinhoDTO atualizarQuantidade(String emailUsuario, Long itemId, ItemCarrinhoAtualizacaoDTO dto) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Carrinho carrinho = obterCarrinhoDoUsuario(usuario.getId());

        ItemCarrinho item = itemCarrinhoRepository.findById(itemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item do carrinho não encontrado: " + itemId));

        // Valida se o item pertence ao carrinho do usuário
        if (!item.getCarrinho().getId().equals(carrinho.getId())) {
            throw new RecursoNaoEncontradoException("Item do carrinho não encontrado: " + itemId);
        }

        validarEstoque(item.getProduto(), dto.quantidade());

        item.setQuantidade(dto.quantidade());
        itemCarrinhoRepository.save(item);
        carrinhoRepository.save(carrinho);

        return ItemCarrinhoDTO.from(item);
    }

    @Transactional
    public void removerItem(String emailUsuario, Long itemId) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Carrinho carrinho = obterCarrinhoDoUsuario(usuario.getId());

        ItemCarrinho item = itemCarrinhoRepository.findById(itemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item do carrinho não encontrado: " + itemId));

        if (!item.getCarrinho().getId().equals(carrinho.getId())) {
            throw new RecursoNaoEncontradoException("Item do carrinho não encontrado: " + itemId);
        }

        carrinho.removerItem(item);
        itemCarrinhoRepository.delete(item);
        carrinhoRepository.save(carrinho);
    }

    // ==================== PRIVADOS ====================

    private Carrinho criarCarrinhoVazio(Usuario usuario) {
        Carrinho carrinho = new Carrinho();
        carrinho.setUsuario(usuario);
        return carrinhoRepository.save(carrinho);
    }

    private Carrinho obterCarrinhoDoUsuario(Long usuarioId) {
        return carrinhoRepository.findByUsuarioIdWithItensAndProdutos(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Carrinho não encontrado para o usuário: " + usuarioId));
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    private Produto buscarProduto(Long produtoId) {
        return produtoRepository.findById(produtoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + produtoId));
    }

    private void validarEstoque(Produto produto, int quantidadeSolicitada) {
        if (produto.getQuantidadeEstoque() < quantidadeSolicitada) {
            throw new RegraNegocioException(
                    String.format("Estoque insuficiente para '%s'. Disponível: %d, Solicitado: %d",
                            produto.getNome(), produto.getQuantidadeEstoque(), quantidadeSolicitada)
            );
        }
    }
}