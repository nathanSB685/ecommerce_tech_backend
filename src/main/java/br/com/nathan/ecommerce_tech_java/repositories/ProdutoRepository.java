package br.com.nathan.ecommerce_tech_java.repositories;

import br.com.nathan.ecommerce_tech_java.models.Produto;
import br.com.nathan.ecommerce_tech_java.models.CategoriaProduto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    @Query("""
        SELECT p FROM Produto p
        WHERE (:categoria IS NULL OR p.categoria = :categoria)
          AND (:nome IS NULL OR LOWER(p.nome) LIKE LOWER(CONCAT('%', :nome, '%')))
          AND (:marca IS NULL OR LOWER(p.marca) LIKE LOWER(CONCAT('%', :marca, '%')))
          AND (:precoMin IS NULL OR p.preco >= :precoMin)
          AND (:precoMax IS NULL OR p.preco <= :precoMax)
          AND (:apenasComEstoque = false OR p.quantidadeEstoque > 0)
        ORDER BY p.nome ASC
        """)
    Page<Produto> findWithFilters(
            Optional<CategoriaProduto> categoria,
            Optional<String> nome,
            Optional<String> marca,
            Optional<BigDecimal> precoMin,
            Optional<BigDecimal> precoMax,
            Optional<Boolean> apenasComEstoque,
            Pageable pageable);
}
