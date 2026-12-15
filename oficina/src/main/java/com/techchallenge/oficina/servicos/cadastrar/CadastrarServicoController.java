package com.techchallenge.oficina.servicos.cadastrar;

import com.techchallenge.oficina.servicos.dominio.ServicoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Tag(name = "Serviços", description = "Cadastro, consulta, atualização e remoção de serviços")
@RestController
@RequestMapping("/servicos")
public class CadastrarServicoController {

	private final CadastrarServicoService service;

	public CadastrarServicoController(CadastrarServicoService service) {
		this.service = service;
	}

	@PostMapping
	@Operation(
			summary = "Cadastrar serviço",
			description = "Cadastra um novo serviço"
	)
	public ResponseEntity<ServicoResponse> cadastrar(@Valid @RequestBody CadastrarServicoRequest request) {
		ServicoResponse servico = service.cadastrar(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(1);
		return ResponseEntity.created(location).body(servico);
	}
}
