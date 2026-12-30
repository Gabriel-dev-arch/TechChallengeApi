package com.techchallenge.oficina.funcionario.dominio;

import com.techchallenge.oficina.funcionario.entidades.Funcionario;

import java.util.Optional;
import java.util.UUID;

public interface FuncionarioRepository {
    Optional<Funcionario> findById(UUID id);
}
