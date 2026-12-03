package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.PedidoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoAtualizacaoStatusDTO;
import br.com.nathan.ecommerce_tech_java.models.StatusPedido;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/pedidos")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Pedidos (Admin)", description = "Gerenciamento de todos os pedidos - acesso restrito a administradores")
@SecurityRequirement(name = "bearerAuth")
public class AdminPedidoController {

    private final PedidoService service;

    public AdminPedidoController(PedidoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar todos os pedidos (ADMIN)",
            description = "Retorna lista paginada de todos os pedidos do sistema, ordenados por data de criação. Suporta page, size, sort.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista paginada de pedidos",
                    content = @Content(schema = @Schema(implementation = Page.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public Page<PedidoRespostaDTO> listarTodos(
            @Parameter(description = "Parâmetros de paginação: page (0-based), size, sort")
            @PageableDefault(size = 20, sort = "dataCriacao") Pageable pageable) {
        return service.listarTodosPaginado(pageable);
    }

    @GetMapping("/por-status")
    @Operation(summary = "Listar pedidos por status (ADMIN)",
            description = "Filtra pedidos por um ou mais status. Ex: ?statuses=PENDENTE,PAGO")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de pedidos filtrados",
                    content = @Content(schema = @Schema(implementation = PedidoRespostaDTO.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public List<PedidoRespostaDTO> listarPorStatus(
            @Parameter(description = "Lista de status separados por vírgula: PENDENTE,PAGO,ENVIADO,ENTREGUE,CANCELADO")
            @RequestParam List<StatusPedido> statuses) {
        return service.listarPorStatus(statuses);
    }

    @GetMapping("/{pedidoId}")
    @Operation(summary = "Buscar pedido por ID (ADMIN)",
            description = "Retorna detalhes completos de qualquer pedido do sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Pedido encontrado",
                    content = @Content(schema = @Schema(implementation = PedidoRespostaDTO.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public PedidoRespostaDTO buscarPorId(@PathVariable Long pedidoId) {
        return service.buscarPorIdAdmin(pedidoId);
    }

    @PutMapping("/{pedidoId}/status")
    @Operation(summary = "Atualizar status do pedido (ADMIN)",
            description = """
                    Altera o status de um pedido seguindo as transições válidas:
                    - PENDENTE → PAGO, CANCELADO
                    - PAGO → ENVIADO, CANCELADO
                    - ENVIADO → ENTREGUE
                    - ENTREGUE → (não pode alterar)
                    - CANCELADO → (não pode alterar)

                    Ao mover para ENVIADO, pode informar código de rastreamento.
                    Ao cancelar, devolve estoque dos produtos.
                    """)
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Status atualizado com sucesso",
                    content = @Content(schema = @Schema(implementation = PedidoRespostaDTO.class))),
            @ApiResponse(responseCode = "400", description = "Transição de status inválida",
                    content = @Content(schema = @Schema(example = "{\"status\":400,\"erro\":\"Transição de status inválida: PENDENTE -> ENVIADO\"}"))),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado")
    })
    public PedidoRespostaDTO atualizarStatus(
            @PathVariable Long pedidoId,
            @RequestBody @Valid PedidoAtualizacaoStatusDTO dto) {
        return service.atualizarStatus(pedidoId, dto);
    }
}