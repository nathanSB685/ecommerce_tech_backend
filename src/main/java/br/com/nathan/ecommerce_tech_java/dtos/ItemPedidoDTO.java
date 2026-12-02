package br.com.nathan.ecommerce_tech_java.dtos;

import br.com.nathan.ecommerce_tech_java.models.CategoriaProduto;
import java.math.BigDecimal;

public record ItemPedidoDTO(
        Long id,
        Long produtoId,
        String produtoNome,
        String produtoMarca,
        CategoriaProduto categoria,
        String imagemUrl,
        Integer quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal
) {
    public static ItemPedidoDTO from(br.com.nathan.ecommerce_tech_java.models.ItemPedido item) {
        var produto = item.getProduto();
        return new ItemPedidoDTO(
                item.getId(),
                produto.getId(),
                item.getProdutoNome(), // Usa o snapshot do nome
                produto.getMarca(),
                produto.getCategoria(),
                produto.getImagemUrl(),
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.getSubtotal()
        );
    }
}