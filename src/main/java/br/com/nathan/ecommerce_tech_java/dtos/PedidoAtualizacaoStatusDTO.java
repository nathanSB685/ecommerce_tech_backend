package br.com.nathan.ecommerce_tech_java.dtos;

import br.com.nathan.ecommerce_tech_java.models.StatusPedido;
import jakarta.validation.constraints.NotNull;

public record PedidoAtualizacaoStatusDTO(

        @NotNull(message = "O status é obrigatório")
        StatusPedido status,

        String codigoRastreamento,

        String observacoes

) {}