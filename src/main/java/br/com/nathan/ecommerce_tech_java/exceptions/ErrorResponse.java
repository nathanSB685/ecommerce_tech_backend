package br.com.nathan.ecommerce_tech_java.exceptions;

import java.time.LocalDateTime;
import java.util.List;

public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String erro,
        String mensagem,
        String path,
        List<CampoErro> campos
) {
  public record CampoErro(String campo, String mensagem) {}
}