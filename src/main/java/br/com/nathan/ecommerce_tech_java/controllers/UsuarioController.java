package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.UsuarioRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.UsuarioRespostaDTO;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.services.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuários", description = "Cadastro, consulta e gerenciamento de usuários")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    // Público: cadastro
    @PostMapping
    @Operation(summary = "Cadastrar novo usuário",
            description = "Cria um novo usuário com role CLIENTE. Requer CPF e e-mail únicos.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Usuário criado com sucesso",
                    content = @Content(schema = @Schema(implementation = UsuarioRespostaDTO.class))),
            @ApiResponse(responseCode = "409", description = "CPF ou e-mail já cadastrado",
                    content = @Content(schema = @Schema(example = "{\"status\":409,\"erro\":\"Este CPF já está cadastrado no sistema.\"}"))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos (validação Bean Validation)",
                    content = @Content(schema = @Schema(example = "{\"status\":400,\"erro\":\"CPF inválido\"}")))
    })
    public ResponseEntity<UsuarioRespostaDTO> registrar(@RequestBody @Valid UsuarioRegistroDTO dto) {
        Usuario usuarioCriado = service.cadastrarUsuario(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioRespostaDTO.from(usuarioCriado));
    }

    // Qualquer usuário logado: seus próprios dados
    @GetMapping("/me")
    @Operation(summary = "Obter meus dados",
            description = "Retorna os dados do usuário autenticado (extraído do token JWT)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Dados do usuário",
                    content = @Content(schema = @Schema(implementation = UsuarioRespostaDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(example = "{\"status\":401,\"erro\":\"Não autenticado. Faça login para continuar.\"}")))
    })
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioRespostaDTO meusDados(@AuthenticationPrincipal UserDetails usuarioLogado) {
        return UsuarioRespostaDTO.from(service.buscarPorEmail(usuarioLogado.getUsername()));
    }

    // Qualquer usuário logado: exclui a própria conta
    @DeleteMapping("/me")
    @Operation(summary = "Excluir minha conta",
            description = "Remove a conta do usuário autenticado")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Conta excluída com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> excluirMinhaConta(@AuthenticationPrincipal UserDetails usuarioLogado) {
        service.deletarPorEmail(usuarioLogado.getUsername());
        return ResponseEntity.noContent().build();
    }

    // Somente ADMIN (regra no SecurityConfig): acesso a qualquer usuário por id
    @GetMapping("/{id}")
    @Operation(summary = "Buscar usuário por ID (ADMIN)",
            description = "Acesso restrito a administradores. Retorna dados de qualquer usuário pelo ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Usuário encontrado",
                    content = @Content(schema = @Schema(implementation = UsuarioRespostaDTO.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)",
                    content = @Content(schema = @Schema(example = "{\"status\":403,\"erro\":\"Você não tem permissão para acessar este recurso.\"}"))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(example = "{\"status\":404,\"erro\":\"Usuário não encontrado: 999\"}")))
    })
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioRespostaDTO buscarPorId(@PathVariable Long id) {
        return UsuarioRespostaDTO.from(service.buscarPorId(id));
    }

    // Somente ADMIN (regra no SecurityConfig)
    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir usuário por ID (ADMIN)",
            description = "Acesso restrito a administradores. Remove qualquer usuário pelo ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Usuário excluído com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }
}