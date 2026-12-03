package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.PedidoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.services.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Pedidos (Usuário)", description = "Pedidos do usuário autenticado: criar, listar, buscar e cancelar")
@SecurityRequirement(name = "bearerAuth")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Criar pedido a partir do carrinho",
            description = "Finaliza a compra convertendo o carrinho em pedido. Requer endereço de entrega válido do usuário. Baixa estoque dos produtos.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Pedido criado com sucesso",
                    content = @Content(schema = @Schema(implementation = PedidoRespostaDTO.class))),
            @ApiResponse(responseCode = "400", description = "Carrinho vazio, endereço inválido ou estoque insuficiente",
                    content = @Content(schema = @Schema(example = "{\"status\":400,\"erro\":\"Carrinho vazio. Adicione itens antes de finalizar o pedido.\"}"))),
            @ApiResponse(responseCode = "404", description = "Endereço de entrega não encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<PedidoRespostaDTO> criarPedido(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @RequestBody @Valid PedidoRegistroDTO dto) {
        PedidoRespostaDTO pedido = service.criarPedido(usuarioLogado.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(pedido);
    }

    @GetMapping
    @Operation(summary = "Listar meus pedidos",
            description = "Retorna lista paginada dos pedidos do usuário autenticado, ordenados por data de criação (mais recentes primeiro). Suporta page, size, sort.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista paginada de pedidos",
                    content = @Content(schema = @Schema(implementation = Page.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public Page<PedidoRespostaDTO> listarMeusPedidos(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @Parameter(description = "Parâmetros de paginação: page (0-based), size, sort")
            @PageableDefault(size = 20, sort = "dataCriacao") Pageable pageable) {
        return service.listarMeusPedidosPaginado(usuarioLogado.getUsername(), pageable);
    }

    @GetMapping("/{pedidoId}")
    @Operation(summary = "Buscar pedido por ID",
            description = "Retorna detalhes completos de um pedido específico do usuário autenticado, incluindo itens, endereço e histórico de status.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Pedido encontrado",
                    content = @Content(schema = @Schema(implementation = PedidoRespostaDTO.class))),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado ou não pertence ao usuário",
                    content = @Content(schema = @Schema(example = "{\"status\":404,\"erro\":\"Pedido não encontrado: 999\"}"))),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public PedidoRespostaDTO buscarMeuPedido(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long pedidoId) {
        return service.buscarMeuPedidoPorId(usuarioLogado.getUsername(), pedidoId);
    }

    @DeleteMapping("/{pedidoId}")
    @Operation(summary = "Cancelar meu pedido",
            description = "Cancela um pedido do usuário autenticado. Permitido apenas para pedidos com status PENDENTE ou PAGO. Devolve estoque dos produtos.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Pedido cancelado com sucesso, estoque devolvido"),
            @ApiResponse(responseCode = "400", description = "Pedido não pode ser cancelado (status: ENVIADO, ENTREGUE, CANCELADO)",
                    content = @Content(schema = @Schema(example = "{\"status\":400,\"erro\":\"Pedido não pode ser cancelado. Status atual: ENTREGUE\"}"))),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado ou não pertence ao usuário"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public ResponseEntity<Void> cancelarMeuPedido(
            @AuthenticationPrincipal UserDetails usuarioLogado,
            @PathVariable Long pedidoId) {
        service.cancelarMeuPedido(usuarioLogado.getUsername(), pedidoId);
        return ResponseEntity.noContent().build();
    }
}