package com.techchallenge.oficina.funcionario.consultar;

import com.techchallenge.oficina.funcionario.dominio.FuncionarioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Tag(name = "Funcionario", description = "Funcionário reposável pelo serviço")
@RestController
@RequestMapping("/funcionarios")
public class ConsultarFuncionarioController {

    private final FuncionarioService service;

    public ConsultarFuncionarioController(FuncionarioService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar Funciários", description = "Retorna todos os funcionários cadastrados")
    public ResponseEntity<List<FuncionarioResponse>> consultarFuncionarios() {
        return ResponseEntity.ok(service.consultarFuncionarios());
    }
}
