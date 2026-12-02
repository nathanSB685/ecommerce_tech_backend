package br.com.nathan.ecommerce_tech_java.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CarrinhoRespostaDTO(
        Long id,
        Long usuarioId,
        List<ItemCarrinhoDTO> itens,
        BigDecimal total,
        Integer quantidadeTotalItens,
        boolean vazio,
        LocalDateTime atualizadoEm
) {
    public static CarrinhoRespostaDTO from(br.com.nathan.ecommerce_tech_java.models.Carrinho carrinho) {
        List<ItemCarrinhoDTO> itensDTO = carrinho.getItens().stream()
                .map(ItemCarrinhoDTO::from)
                .toList();

        return new CarrinhoRespostaDTO(
                carrinho.getId(),
                carrinho.getUsuario().getId(),
                itensDTO,
                carrinho.getTotal(),
                carrinho.getQuantidadeTotalItens(),
                carrinho.isVazio(),
                carrinho.getAtualizadoEm()
        );
    }
}