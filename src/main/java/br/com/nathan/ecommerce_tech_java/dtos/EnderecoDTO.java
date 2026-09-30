package br.com.nathan.ecommerce_tech_java.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EnderecoDTO(

        @NotBlank(message = "O logradouro é obrigatório")
        String logradouro,

        String complemento, // opcional (ex: apto, bloco)

        @NotBlank(message = "O número é obrigatório")
        String numero,

        @NotBlank(message = "O bairro é obrigatório")
        String bairro,

        @NotBlank(message = "A cidade é obrigatória")
        String cidade,

        @NotBlank(message = "O estado é obrigatório")
        @Pattern(regexp = "^[A-Z]{2}$", message = "Estado deve ser a sigla com 2 letras, ex: SP")
        String estado,

        @NotBlank(message = "O CEP é obrigatório")
        @Pattern(regexp = "^\\d{5}-?\\d{3}$", message = "CEP inválido, use o formato 00000-000")
        String cep
) {}