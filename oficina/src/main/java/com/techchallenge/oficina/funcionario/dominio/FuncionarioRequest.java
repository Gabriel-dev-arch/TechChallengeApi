package com.techchallenge.oficina.funcionario.dominio;

import com.techchallenge.oficina.funcionario.entidades.Funcionario;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.UUID;

public record FuncionarioRequest(String nome, String email, String senha) {

    public Funcionario from(FuncionarioRequest request) {

        return new Funcionario(request.nome, request.email, Short.valueOf(request.senha), false, true);
    }
}