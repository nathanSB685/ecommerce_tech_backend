package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.CarrinhoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoAtualizacaoDTO;
import br.com.nathan.ecommerce_tech_java.services.CarrinhoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios/me/carrinho")
public class CarrinhoController {

    private final CarrinhoService service;

    public CarrinhoController(CarrinhoService service) {
        this.service = service;
    }

    @GetMapping
    public CarrinhoRespostaDTO obterCarrinho(@AuthenticationPrincipal UserDetails usuarioLogado) {
        return service.obterCarrinho(usuarioLogado.getUsername());
    }

    @PostMapping("/itens")
    public ResponseEntity<ItemCarrinhoDTO> adicionarItem(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @RequestBody @Valid ItemCarrinhoRegistroDTO dto) {
        ItemCarrinhoDTO item = service.adicionarItem(usuarioLogado.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(item);
    }

    @PutMapping("/itens/{itemId}")
    public ItemCarrinhoDTO atualizarQuantidade(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long itemId,
            @RequestBody @Valid ItemCarrinhoAtualizacaoDTO dto) {
        return service.atualizarQuantidade(usuarioLogado.getUsername(), itemId, dto);
    }

    @DeleteMapping("/itens/{itemId}")
    public ResponseEntity<Void> removerItem(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long itemId) {
        service.removerItem(usuarioLogado.getUsername(), itemId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> limparCarrinho(@AuthenticationPrincipal UserDetails usuarioLogado) {
        service.limparCarrinho(usuarioLogado.getUsername());
        return ResponseEntity.noContent().build();
    }
}