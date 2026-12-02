package br.com.nathan.ecommerce_tech_java.repositories;

import br.com.nathan.ecommerce_tech_java.models.Pedido;
import br.com.nathan.ecommerce_tech_java.models.StatusPedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    Page<Pedido> findByUsuarioId(Long usuarioId, Pageable pageable);

    List<Pedido> findByUsuarioIdOrderByDataCriacaoDesc(Long usuarioId);

    @Query("""
        SELECT p FROM Pedido p
        LEFT JOIN FETCH p.itens i
        LEFT JOIN FETCH i.produto
        WHERE p.id = :id
        """)
    Optional<Pedido> findByIdWithItensAndProdutos(Long id);

    @Query("""
        SELECT p FROM Pedido p
        LEFT JOIN FETCH p.itens i
        LEFT JOIN FETCH i.produto
        WHERE p.usuario.id = :usuarioId
        ORDER BY p.dataCriacao DESC
        """)
    List<Pedido> findByUsuarioIdWithItensAndProdutos(Long usuarioId);

    List<Pedido> findByStatus(StatusPedido status);

    List<Pedido> findByStatusIn(List<StatusPedido> statuses);

    boolean existsByUsuarioIdAndId(Long usuarioId, Long pedidoId);
}