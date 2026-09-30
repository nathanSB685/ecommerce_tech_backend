package br.com.nathan.ecommerce_tech_java.dtos;

import br.com.nathan.ecommerce_tech_java.models.Endereco;
import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;

public record EnderecoEntregaRespostaDTO(
        Long id,
        boolean principal,
        String logradouro,
        String complemento,
        String numero,
        String bairro,
        String cidade,
        String estado,
        String cep
) {
    public static EnderecoEntregaRespostaDTO from(EnderecoEntrega entidade) {
        Endereco e = entidade.getEndereco();
        return new EnderecoEntregaRespostaDTO(
                entidade.getId(),
                entidade.isPrincipal(),
                e.getLogradouro(),
                e.getComplemento(),
                e.getNumero(),
                e.getBairro(),
                e.getCidade(),
                e.getEstado(),
                e.getCep()
        );
    }
}