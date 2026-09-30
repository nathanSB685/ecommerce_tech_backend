package br.com.nathan.ecommerce_tech_java.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record EnderecoEntregaRegistroDTO(

        @NotNull(message = "O endereço é obrigatório")
        @Valid
        EnderecoDTO endereco,

        boolean principal
) {}