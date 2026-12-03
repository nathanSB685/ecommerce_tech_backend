package br.com.nathan.ecommerce_tech_java.repositories;

import br.com.nathan.ecommerce_tech_java.models.Carrinho;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CarrinhoRepository extends JpaRepository<Carrinho, Long> {

    Optional<Carrinho> findByUsuarioId(Long usuarioId);

    @Query("SELECT c FROM Carrinho c LEFT JOIN FETCH c.itens WHERE c.usuario.id = :usuarioId")
    Optional<Carrinho> findByUsuarioIdWithItens(Long usuarioId);

    @Query("SELECT c FROM Carrinho c LEFT JOIN FETCH c.itens i LEFT JOIN FETCH i.produto p WHERE c.usuario.id = :usuarioId")
    Optional<Carrinho> findByUsuarioIdWithItensAndProdutos(Long usuarioId);

    boolean existsByUsuarioId(Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);
}