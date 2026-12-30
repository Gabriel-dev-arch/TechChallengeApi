package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.shared.web.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WebhookOrcamentoControllerTest {

    private static final String SEGREDO = "segredo-do-webhook-com-pelo-menos-32-caracteres";
    private static final String ROTA = "/webhooks/orcamentos";

    @Mock
    private DecidirOrcamentoService decidirOrcamentoService;

    private final AssinaturaHmac assinaturaHmac = new AssinaturaHmac(SEGREDO, "WEBHOOK_SECRET");
    private final UUID ordemServicoID = UUID.randomUUID();
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        var controller = new WebhookOrcamentoController(decidirOrcamentoService, JsonMapper.builder().build(), SEGREDO);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @ParameterizedTest
    @EnumSource(Decisao.class)
    @DisplayName("Assinatura correta registra a decisão")
    void deveRegistrarDecisaoAssinada(Decisao decisao) throws Exception {
        String corpo = corpo(decisao.name());

        enviar(corpo, assinaturaHmac.assinar(corpo), 200);

        verify(decidirOrcamentoService).decidir(ordemServicoID, decisao);
    }

    @Test
    @DisplayName("Sem assinatura responde 401")
    void deveRejeitarSemAssinatura() throws Exception {
        mockMvc.perform(post(ROTA).contentType(MediaType.APPLICATION_JSON).content(corpo("APROVAR")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(decidirOrcamentoService);
    }

    @Test
    @DisplayName("Assinatura de outro corpo responde 401")
    void deveRejeitarCorpoAlterado() throws Exception {
        enviar(corpo("APROVAR"), assinaturaHmac.assinar(corpo("RECUSAR")), 401);

        verifyNoInteractions(decidirOrcamentoService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "null", "não é json", "{\"decisao\":\"APROVAR\"}",
            "{\"ordemServicoId\":\"123\",\"decisao\":\"APROVAR\"}",
            "{\"ordemServicoId\":\"8d3f0c1e-6f0a-4b57-9d1c-2f1f5a0b7c11\",\"decisao\":\"TALVEZ\"}"})
    @DisplayName("Corpo assinado, mas fora do formato, responde 400")
    void deveRejeitarCorpoInvalido(String corpo) throws Exception {
        enviar(corpo, assinaturaHmac.assinar(corpo), 400);

        verifyNoInteractions(decidirOrcamentoService);
    }

    private void enviar(String corpo, String assinatura, int statusEsperado) throws Exception {
        mockMvc.perform(post(ROTA).contentType("application/json;charset=UTF-8").content(corpo)
                        .header(WebhookOrcamentoController.HEADER_ASSINATURA, assinatura))
                .andExpect(status().is(statusEsperado));
    }

    private String corpo(String decisao) {
        return "{\"ordemServicoId\":\"" + ordemServicoID + "\",\"decisao\":\"" + decisao + "\"}";
    }
}
