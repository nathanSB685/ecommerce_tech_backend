package br.com.nathan.ecommerce_tech_java.services;

import br.com.nathan.ecommerce_tech_java.dtos.ProdutoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException;
import br.com.nathan.ecommerce_tech_java.models.Produto;
import br.com.nathan.ecommerce_tech_java.models.CategoriaProduto;
import br.com.nathan.ecommerce_tech_java.repositories.ProdutoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class ProdutoService {

    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Produto cadastrarProduto(ProdutoRegistroDTO dto) {
        Produto produto = new Produto();
        preencherDados(produto, dto);
        return repository.save(produto);
    }

    // Paginação: em vez de devolver todos os produtos de uma vez,
    // o cliente passa page/size/sort, ex: GET /api/produtos?page=0&size=20&sort=nome
    public Page<Produto> listarTodos(Pageable pageable) {
        return repository.findAll(pageable);
    }

    // Busca com filtros opcionais (todos os parâmetros são opcionais)
    public Page<Produto> listarComFiltros(
            Optional<CategoriaProduto> categoria,
            Optional<String> nome,
            Optional<String> marca,
            Optional<BigDecimal> precoMin,
            Optional<BigDecimal> precoMax,
            Optional<Boolean> apenasComEstoque,
            Pageable pageable) {
        return repository.findWithFilters(categoria, nome, marca, precoMin, precoMax, apenasComEstoque, pageable);
    }

    public Produto buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + id));
    }

    @Transactional
    public Produto atualizar(Long id, ProdutoRegistroDTO dto) {
        Produto produto = buscarPorId(id); // já lança RecursoNaoEncontradoException se não existir
        preencherDados(produto, dto);
        return repository.save(produto);
    }

    @Transactional
    public void deletar(Long id) {
        if (!repository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Produto não encontrado: " + id);
        }
        repository.deleteById(id);
    }

    private void preencherDados(Produto produto, ProdutoRegistroDTO dto) {
        produto.setNome(dto.nome());
        produto.setMarca(dto.marca());
        produto.setDescricao(dto.descricao());
        produto.setPreco(dto.preco());
        produto.setQuantidadeEstoque(dto.quantidadeEstoque());
        produto.setImagemUrl(dto.imagemUrl());
        produto.setCategoria(dto.categoria());
    }
}