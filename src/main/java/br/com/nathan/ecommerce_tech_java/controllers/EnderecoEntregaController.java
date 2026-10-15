package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRespostaDTO;
import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;
import br.com.nathan.ecommerce_tech_java.services.EnderecoEntregaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// "me" = o usuário dono do token. O id nunca vem da URL, então não dá para acessar dados de outra pessoa.
@RestController
@RequestMapping("/api/usuarios/me/enderecos")
public class EnderecoEntregaController {

    private final EnderecoEntregaService service;

    public EnderecoEntregaController(EnderecoEntregaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EnderecoEntregaRespostaDTO> cadastrar(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @RequestBody @Valid EnderecoEntregaRegistroDTO dto) {
        EnderecoEntrega criado = service.cadastrar(usuarioLogado.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(EnderecoEntregaRespostaDTO.from(criado));
    }

    @GetMapping
    public List<EnderecoEntregaRespostaDTO> listar(@AuthenticationPrincipal UserDetails usuarioLogado) {
        return service.listar(usuarioLogado.getUsername()).stream()
                .map(EnderecoEntregaRespostaDTO::from)
                .toList();
    }

    @DeleteMapping("/{enderecoId}")
    public ResponseEntity<Void> deletar(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long enderecoId) {
        service.deletar(usuarioLogado.getUsername(), enderecoId);
        return ResponseEntity.noContent().build();
    }
}