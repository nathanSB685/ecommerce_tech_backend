package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.ProdutoRegistroDTO;
import br.com.nathan.ecommerce_tech_java.models.Produto;
import br.com.nathan.ecommerce_tech_java.services.ProdutoService;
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
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/produtos")
@Tag(name = "Produtos", description = "Catálogo de produtos (público) e gerenciamento (ADMIN)")
public class ProdutoController {

    private final ProdutoService service;

    public ProdutoController(ProdutoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Cadastrar produto (ADMIN)",
            description = "Cria um novo produto no catálogo. Acesso restrito a administradores.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Produto criado",
                    content = @Content(schema = @Schema(implementation = Produto.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Produto> cadastrar(@RequestBody @Valid ProdutoRegistroDTO dto) {
        Produto produto = service.cadastrarProduto(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(produto);
    }

    @GetMapping
    @Operation(summary = "Listar produtos (público)",
            description = "Retorna lista paginada de produtos. Suporta parâmetros: page, size, sort (ex: ?page=0&size=20&sort=nome,asc)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista paginada de produtos",
                    content = @Content(schema = @Schema(implementation = Page.class)))
    })
    public Page<Produto> listarTodos(
            @Parameter(description = "Parâmetros de paginação: page (0-based), size, sort")
            @PageableDefault(size = 20, sort = "nome") Pageable pageable) {
        return service.listarTodos(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar produto por ID (público)",
            description = "Retorna detalhes de um produto específico")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Produto encontrado",
                    content = @Content(schema = @Schema(implementation = Produto.class))),
            @ApiResponse(responseCode = "404", description = "Produto não encontrado",
                    content = @Content(schema = @Schema(example = "{\"status\":404,\"erro\":\"Produto não encontrado: 999\"}")))
    })
    public Produto buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar produto (ADMIN)",
            description = "Atualiza todos os campos de um produto. Acesso restrito a administradores.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Produto atualizado",
                    content = @Content(schema = @Schema(implementation = Produto.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Produto não encontrado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    @SecurityRequirement(name = "bearerAuth")
    public Produto atualizar(@PathVariable Long id, @RequestBody @Valid ProdutoRegistroDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir produto (ADMIN)",
            description = "Remove um produto do catálogo. Acesso restrito a administradores.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Produto excluído com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado (não é ADMIN)"),
            @ApiResponse(responseCode = "404", description = "Produto não encontrado")
    })
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build(); // 204, sem corpo
    }
}