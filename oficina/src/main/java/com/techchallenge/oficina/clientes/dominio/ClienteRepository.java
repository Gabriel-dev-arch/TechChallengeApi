package com.techchallenge.oficina.clientes.dominio;

import com.techchallenge.oficina.clientes.entidades.Cliente;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;

import java.util.Optional;
import java.util.UUID;

public interface ClienteRepository {

	boolean existsByDocumento(String documento);

	boolean existsByDocumentoAndIdNot(String documento, UUID id);

	Optional<Cliente> findByDocumento(String documento);

	Optional<Cliente> findById(UUID id);

	PageResult<Cliente> findAll(PageQuery query);

	Cliente saveAndFlush(Cliente cliente);

	boolean existsById(UUID id);

	void deleteById(UUID id);

	void flush();
}
