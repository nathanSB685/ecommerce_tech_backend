package br.com.nathan.ecommerce_tech_java.dtos;

import br.com.nathan.ecommerce_tech_java.models.StatusPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoRespostaDTO(
        Long id,
        Long usuarioId,
        String usuarioNome,
        String usuarioEmail,
        List<ItemPedidoDTO> itens,
        EnderecoDTO enderecoEntrega,
        StatusPedido status,
        BigDecimal total,
        Integer quantidadeTotalItens,
        LocalDateTime dataCriacao,
        LocalDateTime dataAtualizacao,
        LocalDateTime dataPagamento,
        LocalDateTime dataEnvio,
        LocalDateTime dataEntrega,
        LocalDateTime dataCancelamento,
        String codigoRastreamento,
        String observacoes
) {
    public static PedidoRespostaDTO from(br.com.nathan.ecommerce_tech_java.models.Pedido pedido) {
        List<ItemPedidoDTO> itensDTO = pedido.getItens().stream()
                .map(ItemPedidoDTO::from)
                .toList();

        EnderecoDTO enderecoDTO = null;
        if (pedido.getEnderecoEntrega() != null) {
            var e = pedido.getEnderecoEntrega();
            enderecoDTO = new EnderecoDTO(
                    e.getLogradouro(),
                    e.getComplemento(),
                    e.getNumero(),
                    e.getBairro(),
                    e.getCidade(),
                    e.getEstado(),
                    e.getCep()
            );
        }

        return new PedidoRespostaDTO(
                pedido.getId(),
                pedido.getUsuario().getId(),
                pedido.getUsuario().getNome(),
                pedido.getUsuario().getEmail(),
                itensDTO,
                enderecoDTO,
                pedido.getStatus(),
                pedido.getTotal(),
                pedido.getQuantidadeTotalItens(),
                pedido.getDataCriacao(),
                pedido.getDataAtualizacao(),
                pedido.getDataPagamento(),
                pedido.getDataEnvio(),
                pedido.getDataEntrega(),
                pedido.getDataCancelamento(),
                pedido.getCodigoRastreamento(),
                pedido.getObservacoes()
        );
    }
}