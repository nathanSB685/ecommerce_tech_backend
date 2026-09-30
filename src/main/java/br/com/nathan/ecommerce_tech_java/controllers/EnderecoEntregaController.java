package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRespostaDTO;
import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;
import br.com.nathan.ecommerce_tech_java.services.EnderecoEntregaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios/{usuarioId}/enderecos")
public class EnderecoEntregaController {

    private final EnderecoEntregaService service;

    public EnderecoEntregaController(EnderecoEntregaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EnderecoEntregaRespostaDTO> cadastrar(
            @PathVariable Long usuarioId,
            @RequestBody @Valid EnderecoEntregaRegistroDTO dto) {
        EnderecoEntrega criado = service.cadastrar(usuarioId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(EnderecoEntregaRespostaDTO.from(criado));
    }

    @GetMapping
    public List<EnderecoEntregaRespostaDTO> listar(@PathVariable Long usuarioId) {
        return service.listarPorUsuario(usuarioId).stream()
                .map(EnderecoEntregaRespostaDTO::from)
                .toList();
    }

    @DeleteMapping("/{enderecoId}")
    public ResponseEntity<Void> deletar(@PathVariable Long usuarioId, @PathVariable Long enderecoId) {
        service.deletar(usuarioId, enderecoId);
        return ResponseEntity.noContent().build();
    }
}