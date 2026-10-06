package br.com.nathan.ecommerce_tech_java.dtos;

public record TokenRespostaDTO(
        String token,
        String tipo,
        long expiraEmSegundos
) {
    public static TokenRespostaDTO of(String token, long expiraEmSegundos) {
        return new TokenRespostaDTO(token, "Bearer", expiraEmSegundos);
    }
}
