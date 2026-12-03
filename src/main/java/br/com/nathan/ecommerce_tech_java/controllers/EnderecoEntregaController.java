package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRespostaDTO;
import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;
import br.com.nathan.ecommerce_tech_java.services.EnderecoEntregaService;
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

import java.util.List;

// "me" = o usuário dono do token. O id nunca vem da URL, então não dá para acessar dados de outra pessoa.
@RestController
@RequestMapping("/api/usuarios/me/enderecos")
@Tag(name = "Endereços de Entrega", description = "Gerenciamento de endereços do usuário autenticado")
@SecurityRequirement(name = "bearerAuth")
public class EnderecoEntregaController {

    private final EnderecoEntregaService service;

    public EnderecoEntregaController(EnderecoEntregaService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Cadastrar endereço de entrega",
            description = "Adiciona um novo endereço. O primeiro endereço cadastrado torna-se automaticamente o principal.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Endereço criado",
                    content = @Content(schema = @Schema(implementation = EnderecoEntregaRespostaDTO.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<EnderecoEntregaRespostaDTO> cadastrar(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @RequestBody @Valid EnderecoEntregaRegistroDTO dto) {
        EnderecoEntrega criado = service.cadastrar(usuarioLogado.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(EnderecoEntregaRespostaDTO.from(criado));
    }

    @GetMapping
    @Operation(summary = "Listar meus endereços",
            description = "Retorna todos os endereços de entrega do usuário autenticado. O campo 'principal' indica o endereço padrão.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de endereços",
                    content = @Content(schema = @Schema(implementation = EnderecoEntregaRespostaDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public List<EnderecoEntregaRespostaDTO> listar(@AuthenticationPrincipal UserDetails usuarioLogado) {
        return service.listar(usuarioLogado.getUsername()).stream()
                .map(EnderecoEntregaRespostaDTO::from)
                .toList();
    }

    @DeleteMapping("/{enderecoId}")
    @Operation(summary = "Excluir endereço de entrega",
            description = "Remove um endereço. Se era o principal e existem outros, o mais antigo torna-se o novo principal.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Endereço excluído com sucesso"),
            @ApiResponse(responseCode = "404", description = "Endereço não encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<Void> deletar(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long enderecoId) {
        service.deletar(usuarioLogado.getUsername(), enderecoId);
        return ResponseEntity.noContent().build();
    }
}