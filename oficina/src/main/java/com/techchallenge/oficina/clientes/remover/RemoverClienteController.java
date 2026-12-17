package com.techchallenge.oficina.clientes.remover;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Clientes", description = "Cadastro, consulta, atualização e remoção de clientes")
@RestController
@RequestMapping("/clientes")
public class RemoverClienteController {

	private final RemoverClienteService service;

	public RemoverClienteController(RemoverClienteService service) {
		this.service = service;
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Remover cliente", description = "Remove um cliente")
	public void remover(@PathVariable UUID id) {
		service.remover(id);
	}
}
