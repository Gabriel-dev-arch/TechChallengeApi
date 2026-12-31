package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.dominio.exception.AssinaturaInvalidaException;
import com.techchallenge.oficina.ordemservico.dominio.exception.NotificacaoInvalidaException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Tag(name = "Aprovação externa do orçamento", description = "Aprovação e recusa sem login: webhook assinado e link do e-mail")
@RestController
@RequestMapping("/webhooks/orcamentos")
public class WebhookOrcamentoController {

    static final String HEADER_ASSINATURA = "X-Assinatura";

    private final DecidirOrcamentoService decidirOrcamentoService;
    private final JsonMapper jsonMapper;
    private final AssinaturaHmac assinaturaHmac;

    public WebhookOrcamentoController(DecidirOrcamentoService decidirOrcamentoService, JsonMapper jsonMapper,
                                      @Value("${seguranca.webhook.secret}") String segredo) {
        this.decidirOrcamentoService = decidirOrcamentoService;
        this.jsonMapper = jsonMapper;
        this.assinaturaHmac = new AssinaturaHmac(segredo, "WEBHOOK_SECRET");
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirements
    @Operation(summary = "Receber decisão do orçamento", description = "O header X-Assinatura leva o HMAC-SHA256 do corpo, em hexadecimal")
    public ResponseEntity<Void> receber(
            @RequestHeader(name = HEADER_ASSINATURA, required = false) String assinatura,
            // String porque a assinatura é do corpo exatamente como chegou
            @RequestBody @Schema(implementation = NotificacaoOrcamentoRequest.class) String corpo) {
        if (!assinaturaHmac.confere(corpo, assinatura)) {
            throw new AssinaturaInvalidaException();
        }
        NotificacaoOrcamentoRequest notificacao = ler(corpo);
        decidirOrcamentoService.decidir(notificacao.ordemServicoId(), notificacao.decisao());
        return ResponseEntity.ok().build();
    }

    private NotificacaoOrcamentoRequest ler(String corpo) {
        NotificacaoOrcamentoRequest notificacao;
        try {
            notificacao = jsonMapper.readValue(corpo, NotificacaoOrcamentoRequest.class);
        } catch (JacksonException e) {
            throw new NotificacaoInvalidaException();
        }
        if (notificacao == null || notificacao.incompleta()) {
            throw new NotificacaoInvalidaException();
        }
        return notificacao;
    }
}
