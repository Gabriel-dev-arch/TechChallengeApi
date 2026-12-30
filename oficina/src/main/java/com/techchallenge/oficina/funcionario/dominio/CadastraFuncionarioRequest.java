package com.techchallenge.oficina.funcionario.dominio;

import com.techchallenge.oficina.funcionario.entidades.Funcionario;

public record CadastraFuncionarioRequest(String nome, String email, String senha) {

    public Funcionario toEntity(String senhaHash) {
        return new Funcionario(nome, email, senhaHash, false, true);
    }
}