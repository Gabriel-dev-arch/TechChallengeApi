package com.techchallenge.oficina.ordemservico.cadastrar;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Ordem de Serviço (cliente)", description = "Acompanhamento, aprovação e recusa da ordem de serviço pelo próprio cliente")
@RestController
@RequestMapping("/public/os/{id}")
public class ClienteAprovaRecusaOSController {

    private final ClienteAprovaRecusaOSService service;

    public ClienteAprovaRecusaOSController(ClienteAprovaRecusaOSService service) {
        this.service = service;
    }

    @PostMapping("/recusar")
    @Operation(summary = "Recusar orçamento da OS", description = "Recusa o orçamento e libera as peças reservadas para a OS")
    public ResponseEntity<Void> recusar(@PathVariable("id") UUID id) {
        service.recusaOS(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/aprovar")
    @Operation(summary = "Aprovar orçamento da OS", description = "Aprova o orçamento da OS que está aguardando aprovação")
    public ResponseEntity<Void> aprovar(@PathVariable("id") UUID id) {
        service.aprovaOS(id);
        return ResponseEntity.ok().build();
    }
}
