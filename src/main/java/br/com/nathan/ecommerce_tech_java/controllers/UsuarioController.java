package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.UsuarioRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.UsuarioRespostaDTO;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.services.UsuarioService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    // Público: cadastro
    @PostMapping
    public ResponseEntity<UsuarioRespostaDTO> registrar(@RequestBody @Valid UsuarioRegistroDTO dto) {
        Usuario usuarioCriado = service.cadastrarUsuario(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioRespostaDTO.from(usuarioCriado));
    }

    // Qualquer usuário logado: seus próprios dados
    @GetMapping("/me")
    public UsuarioRespostaDTO meusDados(@AuthenticationPrincipal UserDetails usuarioLogado) {
        return UsuarioRespostaDTO.from(service.buscarPorEmail(usuarioLogado.getUsername()));
    }

    // Qualquer usuário logado: exclui a própria conta
    @DeleteMapping("/me")
    public ResponseEntity<Void> excluirMinhaConta(@AuthenticationPrincipal UserDetails usuarioLogado) {
        service.deletarPorEmail(usuarioLogado.getUsername());
        return ResponseEntity.noContent().build();
    }

    // Somente ADMIN (regra no SecurityConfig): acesso a qualquer usuário por id
    @GetMapping("/{id}")
    public UsuarioRespostaDTO buscarPorId(@PathVariable Long id) {
        return UsuarioRespostaDTO.from(service.buscarPorId(id));
    }

    // Somente ADMIN (regra no SecurityConfig)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }
}