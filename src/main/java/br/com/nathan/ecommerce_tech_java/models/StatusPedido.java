package br.com.nathan.ecommerce_tech_java.models;

public enum StatusPedido {
    PENDENTE("Aguardando pagamento"),
    PAGO("Pagamento confirmado"),
    ENVIADO("Enviado para transportadora"),
    ENTREGUE("Entregue ao cliente"),
    CANCELADO("Cancelado");

    private final String descricao;

    StatusPedido(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}