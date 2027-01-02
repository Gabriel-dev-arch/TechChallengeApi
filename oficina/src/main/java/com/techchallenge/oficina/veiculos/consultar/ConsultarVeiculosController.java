package com.techchallenge.oficina.veiculos.consultar;

import com.techchallenge.oficina.veiculos.dominio.VeiculoResponse;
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

@Tag(name = "Veículos", description = "Cadastro, consulta, atualização e remoção de veículos")
@RestController
@RequestMapping("/veiculos")
public class ConsultarVeiculosController {

	private final ConsultarVeiculosService service;

	public ConsultarVeiculosController(ConsultarVeiculosService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(
			summary = "Consultar veículos pela placa",
			description = "Consulta os veículos pela placa"
	)
	public PagedModel<VeiculoResponse> listar(@RequestParam(required = false) String placa,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return PagedModelFactory.from(service.listar(placa, new PageQuery(page, size)), Sort.by("placa"));
	}

	@GetMapping("/{id}")
	@Operation(
			summary = "Consultar veículo pelo ID",
			description = "Retorna os dados de um veículo"
	)
	public VeiculoResponse buscar(@PathVariable UUID id) {
		return service.buscar(id);
	}
}
