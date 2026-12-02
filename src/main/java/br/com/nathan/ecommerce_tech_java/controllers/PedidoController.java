package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.PedidoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.services.PedidoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios/me/pedidos")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PedidoRespostaDTO> criarPedido(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @RequestBody @Valid PedidoRegistroDTO dto) {
        PedidoRespostaDTO pedido = service.criarPedido(usuarioLogado.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(pedido);
    }

    @GetMapping
    public Page<PedidoRespostaDTO> listarMeusPedidos(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PageableDefault(size = 20, sort = "dataCriacao") Pageable pageable) {
        return service.listarMeusPedidosPaginado(usuarioLogado.getUsername(), pageable);
    }

    @GetMapping("/{pedidoId}")
    public PedidoRespostaDTO buscarMeuPedido(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long pedidoId) {
        return service.buscarMeuPedidoPorId(usuarioLogado.getUsername(), pedidoId);
    }

    @DeleteMapping("/{pedidoId}")
    public ResponseEntity<Void> cancelarMeuPedido(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long pedidoId) {
        service.cancelarMeuPedido(usuarioLogado.getUsername(), pedidoId);
        return ResponseEntity.noContent().build();
    }
}