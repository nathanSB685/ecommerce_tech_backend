package br.com.nathan.ecommerce_tech_java.controllers;

import br.com.nathan.ecommerce_tech_java.dtos.PedidoRespostaDTO;
import br.com.nathan.ecommerce_tech_java.dtos.PedidoAtualizacaoStatusDTO;
import br.com.nathan.ecommerce_tech_java.models.StatusPedido;
import br.com.nathan.ecommerce_tech_java.services.PedidoService;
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
public class AdminPedidoController {

    private final PedidoService service;

    public AdminPedidoController(PedidoService service) {
        this.service = service;
    }

    @GetMapping
    public Page<PedidoRespostaDTO> listarTodos(
            @PageableDefault(size = 20, sort = "dataCriacao") Pageable pageable) {
        return service.listarTodosPaginado(pageable);
    }

    @GetMapping("/por-status")
    public List<PedidoRespostaDTO> listarPorStatus(
            @RequestParam List<StatusPedido> statuses) {
        return service.listarPorStatus(statuses);
    }

    @GetMapping("/{pedidoId}")
    public PedidoRespostaDTO buscarPorId(@PathVariable Long pedidoId) {
        return service.buscarPorIdAdmin(pedidoId);
    }

    @PutMapping("/{pedidoId}/status")
    public PedidoRespostaDTO atualizarStatus(
            @PathVariable Long pedidoId,
            @RequestBody @Valid PedidoAtualizacaoStatusDTO dto) {
        return service.atualizarStatus(pedidoId, dto);
    }
}