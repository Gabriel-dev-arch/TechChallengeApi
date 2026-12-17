package com.techchallenge.oficina.servicos.consultar;

import com.techchallenge.oficina.servicos.dominio.ServicoResponse;
import com.techchallenge.oficina.servicos.entidades.Servico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Serviços", description = "Cadastro, consulta, atualização e remoção de serviços")
@RestController
@RequestMapping("/servicos")
public class ConsultarServicoController {

	private final ConsultarServicoService service;

	public ConsultarServicoController(ConsultarServicoService service) {
		this.service = service;
	}

	@GetMapping("/{id}")
	@Operation(summary = "Buscar serviço pelo ID", description = "Retorna os dados de um serviço")
	public ResponseEntity<ServicoResponse> consultar(@PathVariable UUID id) {
		ServicoResponse servico = service.listar(id);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(servico.id());
		return ResponseEntity.created(location).body(servico);
	}

	@GetMapping
	@Operation(summary = "Listar serviços", description = "Lista todos os serviços cadastrados")
	public ResponseEntity<List<ServicoResponse>> listarTodos() {
		return ResponseEntity.ok(service.listarTodos());
	}

	@GetMapping("/descricao")
	@Operation(summary = "Listar serviços por palavra-chave", description = "Lista os serviços cuja descrição contém a palavra-chave")
	public ResponseEntity<List<Servico>> buscarPorDescricao(@RequestBody ConsultarPorDescricaoServicoRequest request) {
		return ResponseEntity.ok(service.buscarPorDescricao(request.descricao()));
	}
}
