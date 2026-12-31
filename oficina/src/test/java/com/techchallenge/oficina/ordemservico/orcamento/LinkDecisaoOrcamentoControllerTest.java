package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.dominio.exception.OrdemServicoNaoEncontradaException;
import com.techchallenge.oficina.ordemservico.dominio.exception.TransicaoInvalidaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class LinkDecisaoOrcamentoControllerTest {

    private static final String SEGREDO = "segredo-do-link-com-pelo-menos-32-caracteres";
    private static final String ROTA = "/public/orcamentos/decisao";

    @Mock
    private DecidirOrcamentoService decidirOrcamentoService;

    private final UUID ordemServicoID = UUID.randomUUID();
    private final TokenDecisaoOrcamento tokens = new TokenDecisaoOrcamento(SEGREDO, 48);
    private final String token = tokens.gerar(ordemServicoID);
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new LinkDecisaoOrcamentoController(tokens, decidirOrcamentoService)).build();
    }

    @Test
    @DisplayName("Abrir o link só mostra a confirmação, sem decidir nada")
    void getNaoDeveRegistrarDecisao() throws Exception {
        mockMvc.perform(get(ROTA).param("token", token).param("acao", "aprovar"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(content().string(allOf(containsString("Aprovar o orçamento?"),
                        containsString("value=\"" + token + "\""), containsString("value=\"APROVAR\""))));

        verifyNoInteractions(decidirOrcamentoService);
    }

    @ParameterizedTest
    @CsvSource({"aprovar, APROVAR, Orçamento aprovado", "RECUSAR, RECUSAR, Orçamento recusado"})
    @DisplayName("Confirmar registra a decisão")
    void postDeveRegistrarDecisao(String acao, Decisao decisao, String titulo) throws Exception {
        mockMvc.perform(post(ROTA).param("token", token).param("acao", acao))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(titulo)));

        verify(decidirOrcamentoService).decidir(ordemServicoID, decisao);
    }

    @Test
    @DisplayName("Token expirado ou alterado responde 400 e não decide nada")
    void deveRejeitarTokenInvalido() throws Exception {
        String expirado = new TokenDecisaoOrcamento(SEGREDO, -1).gerar(ordemServicoID);

        mockMvc.perform(post(ROTA).param("token", expirado).param("acao", "aprovar"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("expirou")));
        mockMvc.perform(post(ROTA).param("token", token + "0").param("acao", "aprovar"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(ROTA).param("token", token + "0").param("acao", "aprovar"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(decidirOrcamentoService);
    }

    @Test
    @DisplayName("Link sem token ou com ação desconhecida responde 400")
    void deveRejeitarLinkIncompleto() throws Exception {
        mockMvc.perform(get(ROTA)).andExpect(status().isBadRequest());
        mockMvc.perform(get(ROTA).param("acao", "aprovar")).andExpect(status().isBadRequest());
        mockMvc.perform(get(ROTA).param("token", token).param("acao", "<script>")).andExpect(status().isBadRequest());

        verifyNoInteractions(decidirOrcamentoService);
    }

    @Test
    @DisplayName("Orçamento já decidido responde 409")
    void deveAvisarQueJaFoiDecidido() throws Exception {
        doThrow(new TransicaoInvalidaException("...")).when(decidirOrcamentoService)
                .decidir(ordemServicoID, Decisao.RECUSAR);

        mockMvc.perform(post(ROTA).param("token", token).param("acao", "recusar"))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("não está mais aguardando")));
    }

    @Test
    @DisplayName("OS inexistente responde 404")
    void deveAvisarQueAOSNaoExiste() throws Exception {
        doThrow(new OrdemServicoNaoEncontradaException(ordemServicoID)).when(decidirOrcamentoService)
                .decidir(ordemServicoID, Decisao.APROVAR);

        mockMvc.perform(post(ROTA).param("token", token).param("acao", "aprovar")).andExpect(status().isNotFound());
    }
}
