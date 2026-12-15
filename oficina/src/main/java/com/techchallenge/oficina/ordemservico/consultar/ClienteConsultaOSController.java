package com.techchallenge.oficina.ordemservico.consultar;

import com.techchallenge.oficina.ordemservico.dominio.response.OrdemServicoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Ordem de Serviço (cliente)", description = "Acompanhamento, aprovação e recusa da ordem de serviço pelo próprio cliente")
@RestController
@RequestMapping("/public/os")
public class ClienteConsultaOSController {

    private final ConsultarOSService service;

    public ClienteConsultaOSController(ConsultarOSService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Acompanhar status da OS", description = "Retorna a OS do cliente autenticado com o status atual")
    public ResponseEntity<OrdemServicoResponse> consultarStatus(@PathVariable UUID id) {
        return ResponseEntity.ok(service.consultarStatusOS(id));
    }
}
