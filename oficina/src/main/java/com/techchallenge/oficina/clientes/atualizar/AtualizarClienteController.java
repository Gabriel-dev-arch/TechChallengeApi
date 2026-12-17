package com.techchallenge.oficina.clientes.atualizar;

import com.techchallenge.oficina.clientes.dominio.ClienteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Clientes", description = "Cadastro, consulta, atualização e remoção de clientes")
@RestController
@RequestMapping("/clientes")
public class AtualizarClienteController {

	private final AtualizarClienteService service;

	public AtualizarClienteController(AtualizarClienteService service) {
		this.service = service;
	}

	@PutMapping("/{id}")
	@Operation(
			summary = "Atualizar cliente",
			description = "Atualiza os dados de um cliente"
	)
	public ClienteResponse atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarClienteRequest request) {
		return service.atualizar(id, request);
	}
}
