package com.techchallenge.oficina.veiculos.dominio;

import com.techchallenge.oficina.veiculos.entidades.Veiculo;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;

import java.util.Optional;
import java.util.UUID;

public interface VeiculoRepository {

	boolean existsByPlaca(String placa);

	boolean existsByPlacaAndIdNot(String placa, UUID id);

	Optional<Veiculo> findByPlaca(String placa);

	Optional<Veiculo> findById(UUID id);

	PageResult<Veiculo> findAll(PageQuery query);

	Veiculo saveAndFlush(Veiculo veiculo);

	boolean existsById(UUID id);

	void deleteById(UUID id);

	void flush();
}
