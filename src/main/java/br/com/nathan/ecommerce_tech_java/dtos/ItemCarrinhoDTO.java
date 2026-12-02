package br.com.nathan.ecommerce_tech_java.dtos;

import br.com.nathan.ecommerce_tech_java.models.CategoriaProduto;
import java.math.BigDecimal;

public record ItemCarrinhoDTO(
        Long id,
        Long produtoId,
        String produtoNome,
        String produtoMarca,
        CategoriaProduto categoria,
        String imagemUrl,
        Integer quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal,
        Integer estoqueDisponivel
) {
    public static ItemCarrinhoDTO from(br.com.nathan.ecommerce_tech_java.models.ItemCarrinho item) {
        var produto = item.getProduto();
        return new ItemCarrinhoDTO(
                item.getId(),
                produto.getId(),
                produto.getNome(),
                produto.getMarca(),
                produto.getCategoria(),
                produto.getImagemUrl(),
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.getSubtotal(),
                produto.getQuantidadeEstoque()
        );
    }
}