package com.techchallenge.oficina.funcionario.consultar;

import com.techchallenge.oficina.funcionario.dominio.CadastraFuncionarioRequest;
import com.techchallenge.oficina.funcionario.dominio.FuncionarioRepository;
import com.techchallenge.oficina.funcionario.dominio.FuncionarioResponse;
import com.techchallenge.oficina.funcionario.entidades.Funcionario;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FuncionarioService {

    private final FuncionarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    public FuncionarioService(FuncionarioRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<FuncionarioResponse> consultarFuncionarios() {

        return repository.findAll().stream()
                .map(FuncionarioResponse::from).toList();
    }

    public FuncionarioResponse cadastrarFuncionario(@Valid CadastraFuncionarioRequest request) {

        Funcionario funcionario = request.toEntity(passwordEncoder.encode(request.senha()));

        return FuncionarioResponse.from(repository.save(funcionario));
    }
}
