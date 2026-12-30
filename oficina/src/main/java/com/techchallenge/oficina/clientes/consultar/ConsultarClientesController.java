package com.techchallenge.oficina.clientes.consultar;

import com.techchallenge.oficina.clientes.dominio.ClienteResponse;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.web.PagedModelFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Clientes", description = "Cadastro, consulta, atualização e remoção de clientes")
@RestController
@RequestMapping("/clientes")
public class ConsultarClientesController {

	private final ConsultarClientesService service;

	public ConsultarClientesController(ConsultarClientesService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Listar clientes", description = "Lista os clientes, com filtro opcional por documento")
	public PagedModel<ClienteResponse> listar(@RequestParam(required = false) String documento,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return PagedModelFactory.from(service.listar(documento, new PageQuery(page, size)), Sort.by("fullName"));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Buscar cliente pelo ID", description = "Retorna os dados de um cliente")
	public ClienteResponse buscar(@PathVariable UUID id) {
		return service.buscar(id);
	}
}
