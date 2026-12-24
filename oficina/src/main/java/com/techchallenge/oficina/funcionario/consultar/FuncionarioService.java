package com.techchallenge.oficina.funcionario.consultar;

import com.techchallenge.oficina.funcionario.dominio.FuncionarioRepository;
import com.techchallenge.oficina.funcionario.dominio.FuncionarioRequest;
import com.techchallenge.oficina.funcionario.dominio.FuncionarioResponse;
import com.techchallenge.oficina.funcionario.entidades.Funcionario;
import jakarta.validation.Valid;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FuncionarioService {

    private final FuncionarioRepository repository;
    private final BCryptPasswordEncoder bCryptPasswordEncoder;

    public FuncionarioService(FuncionarioRepository repository, BCryptPasswordEncoder bCryptPasswordEncoder) {
        this.repository = repository;
        this.bCryptPasswordEncoder = bCryptPasswordEncoder;
    }

    public List<FuncionarioResponse> consultarFuncionarios() {

        return repository.findAll().stream()
                .map(FuncionarioResponse::from).toList();
    }

    public FuncionarioResponse cadastrarFuncionario(@Valid FuncionarioRequest request) {

        Funcionario funcionario = request.from(request);
        funcionario.encriptSenha(Short.valueOf(bCryptPasswordEncoder.encode(request.senha())));

        return FuncionarioResponse.from(repository.save(funcionario));
    }
}
