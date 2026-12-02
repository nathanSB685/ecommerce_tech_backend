package br.com.nathan.ecommerce_tech_java.repositories;

import br.com.nathan.ecommerce_tech_java.models.ItemCarrinho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemCarrinhoRepository extends JpaRepository<ItemCarrinho, Long> {

    Optional<ItemCarrinho> findByCarrinhoIdAndProdutoId(Long carrinhoId, Long produtoId);

    List<ItemCarrinho> findByCarrinhoId(Long carrinhoId);

    void deleteByCarrinhoId(Long carrinhoId);

    boolean existsByCarrinhoIdAndProdutoId(Long carrinhoId, Long produtoId);
}