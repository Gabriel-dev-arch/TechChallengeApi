package com.techchallenge.oficina.veiculos.consultar;

import com.techchallenge.oficina.veiculos.dominio.PlacaValidator;
import com.techchallenge.oficina.veiculos.dominio.VeiculoNaoEncontradoException;
import com.techchallenge.oficina.veiculos.dominio.VeiculoRepository;
import com.techchallenge.oficina.veiculos.dominio.VeiculoResponse;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ConsultarVeiculosService {

	private final VeiculoRepository repository;

	public ConsultarVeiculosService(VeiculoRepository repository) {
		this.repository = repository;
	}

	public PageResult<VeiculoResponse> listar(String placa, PageQuery query) {
		if (placa != null && !placa.isBlank()) {
			var encontrado = repository.findByPlaca(PlacaValidator.normalizar(placa))
					.map(VeiculoResponse::from).stream().toList();
			return new PageResult<>(encontrado, query.page(), query.size(), encontrado.size());
		}
		return repository.findAll(query).map(VeiculoResponse::from);
	}

	public VeiculoResponse buscar(UUID id) {
		return repository.findById(id).map(VeiculoResponse::from)
				.orElseThrow(() -> new VeiculoNaoEncontradoException(id));
	}
}
