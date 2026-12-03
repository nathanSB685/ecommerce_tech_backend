package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.CarrinhoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.ItemCarrinhoAtualizacaoDTO;
import br.com.nathan.ecommerce_tech_java.services.CarrinhoService;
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
@RequestMapping("/api/usuarios/me/carrinho")
@Tag(name = "Carrinho", description = "Gerenciamento do carrinho de compras do usuário autenticado")
@SecurityRequirement(name = "bearerAuth")
public class CarrinhoController {

    private final CarrinhoService service;

    public CarrinhoController(CarrinhoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Obter meu carrinho",
            description = "Retorna o carrinho do usuário autenticado com todos os itens, quantidades, preços e total. Cria carrinho vazio se não existir.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Carrinho encontrado",
                    content = @Content(schema = @Schema(implementation = CarrinhoRespostaDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public CarrinhoRespostaDTO obterCarrinho(@AuthenticationPrincipal UserDetails usuarioLogado) {
        return service.obterCarrinho(usuarioLogado.getUsername());
    }

    @PostMapping("/itens")
    @Operation(summary = "Adicionar item ao carrinho",
            description = "Adiciona um produto ao carrinho. Se o produto já existir, incrementa a quantidade. Valida estoque disponível.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Item adicionado/atualizado",
                    content = @Content(schema = @Schema(implementation = ItemCarrinhoDTO.class))),
            @ApiResponse(responseCode = "400", description = "Estoque insuficiente ou dados inválidos",
                    content = @Content(schema = @Schema(example = "{\"status\":400,\"erro\":\"Estoque insuficiente para 'Mouse Gamer'. Disponível: 5, Solicitado: 10\"}"))),
            @ApiResponse(responseCode = "404", description = "Produto não encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<ItemCarrinhoDTO> adicionarItem(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @RequestBody @Valid ItemCarrinhoRegistroDTO dto) {
        ItemCarrinhoDTO item = service.adicionarItem(usuarioLogado.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(item);
    }

    @PutMapping("/itens/{itemId}")
    @Operation(summary = "Atualizar quantidade de item no carrinho",
            description = "Altera a quantidade de um item já existente no carrinho. Valida estoque disponível.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Quantidade atualizada",
                    content = @Content(schema = @Schema(implementation = ItemCarrinhoDTO.class))),
            @ApiResponse(responseCode = "400", description = "Estoque insuficiente"),
            @ApiResponse(responseCode = "404", description = "Item não encontrado no carrinho"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ItemCarrinhoDTO atualizarQuantidade(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long itemId,
            @RequestBody @Valid ItemCarrinhoAtualizacaoDTO dto) {
        return service.atualizarQuantidade(usuarioLogado.getUsername(), itemId, dto);
    }

    @DeleteMapping("/itens/{itemId}")
    @Operation(summary = "Remover item do carrinho",
            description = "Remove completamente um item do carrinho")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Item removido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Item não encontrado no carrinho"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<Void> removerItem(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long itemId) {
        service.removerItem(usuarioLogado.getUsername(), itemId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    @Operation(summary = "Limpar carrinho",
            description = "Remove todos os itens do carrinho do usuário autenticado")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Carrinho limpo com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<Void> limparCarrinho(@AuthenticationPrincipal UserDetails usuarioLogado) {
        service.limparCarrinho(usuarioLogado.getUsername());
        return ResponseEntity.noContent().build();
    }
}