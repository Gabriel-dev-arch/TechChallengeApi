package com.techchallenge.oficina.funcionario.cadastrar;

import com.techchallenge.oficina.funcionario.consultar.FuncionarioService;
import com.techchallenge.oficina.funcionario.dominio.CadastraFuncionarioRequest;
import com.techchallenge.oficina.funcionario.dominio.FuncionarioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Funcionario", description = "Funcionário reposável pelo serviço")
@RestController
@RequestMapping("/funcionarios")
public class CadastrarFuncionarioController {

        private final FuncionarioService service;

        public CadastrarFuncionarioController(FuncionarioService service) {
            this.service = service;
        }

        @PostMapping
        @Operation(summary = "Cadastrar Funcionários", description = "Cadastrar funcionário")
        public ResponseEntity<FuncionarioResponse> cadastrarFuncionarios(@Valid @RequestBody CadastraFuncionarioRequest request) {

            return ResponseEntity.ok(service.cadastrarFuncionario(request));
        }
    }