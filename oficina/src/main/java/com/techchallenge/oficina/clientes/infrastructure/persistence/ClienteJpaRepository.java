package com.techchallenge.oficina.clientes.infrastructure.persistence;

import com.techchallenge.oficina.clientes.dominio.ClienteRepository;
import com.techchallenge.oficina.clientes.entidades.Cliente;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ClienteJpaRepository extends JpaRepository<Cliente, UUID>, ClienteRepository {

    @Override
    Optional<Cliente> findById(UUID id);

    @Override
    Cliente saveAndFlush(Cliente cliente);

    @Override
    boolean existsById(UUID id);

    @Override
    void deleteById(UUID id);

    @Override
    void flush();

    @Override
    boolean existsByDocumento(String documento);

    @Override
    boolean existsByDocumentoAndIdNot(String documento, UUID id);

    @Override
    Optional<Cliente> findByDocumento(String documento);

    @Override
    default PageResult<Cliente> findAll(PageQuery query) {
        Page<Cliente> page = findAll(PageRequest.of(query.page(), query.size(), Sort.by("fullName")));
        return new PageResult<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
