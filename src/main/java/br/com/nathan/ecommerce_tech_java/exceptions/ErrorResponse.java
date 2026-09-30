package br.com.nathan.ecommerce_tech_java.exceptions;

public class ErrorResponse extends RuntimeException {
  public ErrorResponse(String message) {
    super(message);
  }
}
