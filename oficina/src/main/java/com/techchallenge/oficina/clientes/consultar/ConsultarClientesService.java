package com.techchallenge.oficina.clientes.consultar;

import com.techchallenge.oficina.clientes.dominio.ClienteNaoEncontradoException;
import com.techchallenge.oficina.clientes.dominio.ClienteRepository;
import com.techchallenge.oficina.clientes.dominio.ClienteResponse;
import com.techchallenge.oficina.clientes.dominio.CpfCnpjValidator;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ConsultarClientesService {

	private final ClienteRepository repository;

	public ConsultarClientesService(ClienteRepository repository) {
		this.repository = repository;
	}

	public PageResult<ClienteResponse> listar(String documento, PageQuery query) {
		if (documento != null && !documento.isBlank()) {
			var encontrado = repository.findByDocumento(CpfCnpjValidator.normalizar(documento))
					.map(ClienteResponse::from).stream().toList();
			return new PageResult<>(encontrado, query.page(), query.size(), encontrado.size());
		}
		return repository.findAll(query).map(ClienteResponse::from);
	}

	public ClienteResponse buscar(UUID id) {
		return repository.findById(id).map(ClienteResponse::from)
				.orElseThrow(() -> new ClienteNaoEncontradoException(id));
	}
}
