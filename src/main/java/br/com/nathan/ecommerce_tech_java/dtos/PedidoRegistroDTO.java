package br.com.nathan.ecommerce_tech_java.dtos;

import jakarta.validation.constraints.NotNull;

public record PedidoRegistroDTO(

        @NotNull(message = "O ID do endereço de entrega é obrigatório")
        Long enderecoEntregaId

) {}