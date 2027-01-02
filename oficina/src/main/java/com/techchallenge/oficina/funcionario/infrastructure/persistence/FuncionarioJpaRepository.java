package com.techchallenge.oficina.funcionario.infrastructure.persistence;

import com.techchallenge.oficina.funcionario.dominio.FuncionarioRepository;
import com.techchallenge.oficina.funcionario.entidades.Funcionario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FuncionarioJpaRepository extends JpaRepository<Funcionario, UUID>, FuncionarioRepository {

    @Override
    Optional<Funcionario> findById(UUID id);
}
