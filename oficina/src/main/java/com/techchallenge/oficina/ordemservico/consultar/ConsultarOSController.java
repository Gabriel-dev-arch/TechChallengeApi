package com.techchallenge.oficina.ordemservico.consultar;

import com.techchallenge.oficina.ordemservico.dominio.response.OrdemServicoResponse;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.web.PagedModelFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Ordem de Serviço", description = "Abertura, orçamento e mudança de status das ordens de serviço")
@RestController
@RequestMapping("/ordens-servico")
public class ConsultarOSController {

	private final ConsultarOSService service;

	public ConsultarOSController(ConsultarOSService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Buscar Ordens de Serviço pelo Status", description = "Buscar Ordens de Serviço pelo Status")
	public PagedModel<OrdemServicoResponse> listar(@RequestParam(defaultValue = "0") @Min(0) int page,
												@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
												@RequestParam(required = true) String status) {
		return PagedModelFactory.from(service.listarOrdemServicoEmAberto(StatusOS.de(status),
				new PageQuery(page, size)), Sort.by("createdAt"));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Buscar Ordem de Serviço pelo id", description = "Buscar Ordem de Serviço pelo id")
	public ResponseEntity<OrdemServicoResponse> buscarOSPeloID(@PathVariable UUID id) {
		return ResponseEntity.ok(service.buscarOSPeloID(id));
	}
}
