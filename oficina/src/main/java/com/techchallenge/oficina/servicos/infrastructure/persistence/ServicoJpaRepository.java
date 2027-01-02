package com.techchallenge.oficina.servicos.infrastructure.persistence;

import com.techchallenge.oficina.servicos.dominio.ServicoRepository;
import com.techchallenge.oficina.servicos.entidades.Servico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServicoJpaRepository extends JpaRepository<Servico, UUID>, ServicoRepository {

    @Override
    Optional<Servico> findById(UUID id);

    @Override
    List<Servico> findAll();

    @Override
    List<Servico> findAllById(Iterable<UUID> ids);

    @Override
    Servico saveAndFlush(Servico servico);

    @Override
    boolean existsById(UUID id);

    @Override
    void deleteById(UUID id);

    @Override
    void flush();

    @Override
    List<Servico> findByDescricaoContaining(String descricao);
}
