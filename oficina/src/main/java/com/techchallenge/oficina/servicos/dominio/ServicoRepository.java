package com.techchallenge.oficina.servicos.dominio;

import com.techchallenge.oficina.servicos.entidades.Servico;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServicoRepository {

    List<Servico> findByDescricaoContaining(String descricao);

    Optional<Servico> findById(UUID id);

    List<Servico> findAll();

    List<Servico> findAllById(Iterable<UUID> ids);

    Servico saveAndFlush(Servico servico);

    boolean existsById(UUID id);

    void deleteById(UUID id);

    void flush();
}
