package com.techchallenge.oficina.veiculos.infrastructure.persistence;

import com.techchallenge.oficina.veiculos.dominio.VeiculoRepository;
import com.techchallenge.oficina.veiculos.entidades.Veiculo;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VeiculoJpaRepository extends JpaRepository<Veiculo, UUID>, VeiculoRepository {

    @Override
    Optional<Veiculo> findById(UUID id);

    @Override
    Veiculo saveAndFlush(Veiculo veiculo);

    @Override
    boolean existsById(UUID id);

    @Override
    void deleteById(UUID id);

    @Override
    void flush();

    @Override
    boolean existsByPlaca(String placa);

    @Override
    boolean existsByPlacaAndIdNot(String placa, UUID id);

    @Override
    Optional<Veiculo> findByPlaca(String placa);

    @Override
    default PageResult<Veiculo> findAll(PageQuery query) {
        Page<Veiculo> page = findAll(PageRequest.of(query.page(), query.size(), Sort.by("placa")));
        return new PageResult<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
