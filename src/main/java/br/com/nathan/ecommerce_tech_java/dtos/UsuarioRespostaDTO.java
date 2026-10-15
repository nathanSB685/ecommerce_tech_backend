package br.com.nathan.ecommerce_tech_java.dtos;

import br.com.nathan.ecommerce_tech_java.models.Usuario;

import java.time.LocalDateTime;

// Nunca inclui a senha (nem o hash) na resposta da API
public record UsuarioRespostaDTO(
        Long id,
        String nome,
        String email,
        String celular,
        LocalDateTime dataCriacao
) {
    public static UsuarioRespostaDTO from(Usuario usuario) {
        return new UsuarioRespostaDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getCelular(),
                usuario.getDataCriacao()
        );
    }
}