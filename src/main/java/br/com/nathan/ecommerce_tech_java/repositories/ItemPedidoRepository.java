package br.com.nathan.ecommerce_tech_java.repositories;

import br.com.nathan.ecommerce_tech_java.models.ItemPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemPedidoRepository extends JpaRepository<ItemPedido, Long> {

    List<ItemPedido> findByPedidoId(Long pedidoId);

    void deleteByPedidoId(Long pedidoId);
}