package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.clientes.dominio.ClienteRepository;
import com.techchallenge.oficina.clientes.entidades.Cliente;
import com.techchallenge.oficina.funcionario.dominio.FuncionarioRepository;
import com.techchallenge.oficina.funcionario.entidades.Funcionario;
import com.techchallenge.oficina.ordemservico.cadastrar.request.ItemQuantidade;
import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.pecasinsumos.dominio.PecaInsumoRepository;
import com.techchallenge.oficina.pecasinsumos.dominio.TipoItem;
import com.techchallenge.oficina.pecasinsumos.dominio.UnidadeMedida;
import com.techchallenge.oficina.pecasinsumos.entidades.PecaInsumo;
import com.techchallenge.oficina.support.PostgresTestConfiguration;
import com.techchallenge.oficina.veiculos.dominio.VeiculoRepository;
import com.techchallenge.oficina.veiculos.entidades.Veiculo;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Do orçamento à decisão do cliente, pelo link do e-mail e pelo webhook, sem login nas duas entradas. */
@SpringBootTest(properties = "spring.application.name=oficina-decisao-orcamento-test")
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class DecisaoOrcamentoApiIntegrationTest {

    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static final Pattern TOKEN = Pattern.compile("token=([^&\"]+)&amp;acao=");
    private static final String ROTA_LINK = "/public/orcamentos/decisao";
    private static final int ESPERA_MS = 5000;

    @Autowired MockMvc mockMvc;
    @Autowired OrdemServicoRepository ordens;
    @Autowired ClienteRepository clientes;
    @Autowired VeiculoRepository veiculos;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PecaInsumoRepository estoque;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired JdbcTemplate jdbcTemplate;
    @MockitoBean JavaMailSender mailSender;
    @Value("${seguranca.webhook.secret}") String segredoDoWebhook;

    private UUID ordemServicoID;
    private UUID pecaID;

    @BeforeEach
    void abrirOS() {
        when(mailSender.createMimeMessage()).thenAnswer(chamada -> new MimeMessage((Session) null));
        new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            int numero = CONTADOR.incrementAndGet();
            var peca = estoque.saveAndFlush(new PecaInsumo(TipoItem.PECA, "DEC-" + numero, "Filtro", "Filtro de óleo",
                    UnidadeMedida.UN, BigDecimal.TEN, BigDecimal.TEN));
            var funcionario = funcionarios.saveAndFlush(
                    new Funcionario("Mecânico", "mecanico@email.com", (short) 1, false, true));
            var cliente = clientes.saveAndFlush(new Cliente("Maria", "Silva", "maria@email.com",
                    String.format("%011d", numero), null));
            var veiculo = veiculos.saveAndFlush(new Veiculo(String.format("DEC%04d", numero), "Fiat", "Uno", 2020, cliente));
            var os = new OrdemServico(StatusOS.RECEBIDA, BigDecimal.ZERO, new ArrayList<>(), List.of(), List.of(),
                    null, veiculo, cliente, funcionario);
            os.incluirPecaInsumos(List.of(peca), List.of(new ItemQuantidade(peca.getId(), BigDecimal.valueOf(2))));
            ordemServicoID = ordens.saveAndFlush(os).getId();
            pecaID = peca.getId();
        });
    }

    @Test
    @DisplayName("O link do e-mail aprova o orçamento, e só o POST registra a decisão")
    void linkDoEmailAprovaOrcamento() throws Exception {
        String token = enviarOrcamentoELerToken();

        mockMvc.perform(get(ROTA_LINK).param("token", token).param("acao", "aprovar")).andExpect(status().isOk());
        assertThat(statusDaOS()).isEqualTo("AGUARDANDO_APROVACAO");

        clearInvocations(mailSender);
        mockMvc.perform(post(ROTA_LINK).param("token", token).param("acao", "aprovar")).andExpect(status().isOk());
        assertThat(statusDaOS()).isEqualTo("APROVADA");
        assertThat(emailEnviado()).contains("Aprovada").doesNotContain("token=");

        clearInvocations(mailSender);
        mockMvc.perform(post(ROTA_LINK).param("token", token).param("acao", "aprovar")).andExpect(status().isOk());
        mockMvc.perform(post(ROTA_LINK).param("token", token).param("acao", "recusar")).andExpect(status().isConflict());
        assertThat(statusDaOS()).isEqualTo("APROVADA");
        verify(mailSender, after(500).never()).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("O webhook assinado recusa o orçamento e devolve as peças ao estoque")
    void webhookRecusaOrcamento() throws Exception {
        enviarOrcamentoELerToken();
        assertThat(quantidadeReservada()).isEqualByComparingTo("2");
        String corpo = "{\"ordemServicoId\":\"" + ordemServicoID + "\",\"decisao\":\"RECUSAR\"}";

        chamarWebhook(corpo, "assinatura-errada", 401);
        assertThat(statusDaOS()).isEqualTo("AGUARDANDO_APROVACAO");

        String assinatura = new AssinaturaHmac(segredoDoWebhook, "WEBHOOK_SECRET").assinar(corpo);
        chamarWebhook(corpo, assinatura, 200);
        chamarWebhook(corpo, assinatura, 200);
        assertThat(statusDaOS()).isEqualTo("NEGADA");
        assertThat(quantidadeReservada()).isZero();
    }

    @Test
    @DisplayName("Liberar as rotas externas não abriu as demais")
    void demaisRotasContinuamProtegidas() throws Exception {
        mockMvc.perform(get("/ordens-servico/" + ordemServicoID)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/public/os/" + ordemServicoID + "/aprovar")).andExpect(status().isUnauthorized());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    private String enviarOrcamentoELerToken() throws Exception {
        mockMvc.perform(post("/ordens-servico/" + ordemServicoID + "/orcamento").with(user("admin").roles("ADMIN")))
                .andExpect(status().is2xxSuccessful());
        Matcher token = TOKEN.matcher(emailEnviado());
        assertThat(token.find()).isTrue();
        return token.group(1);
    }

    private String emailEnviado() throws Exception {
        ArgumentCaptor<MimeMessage> mensagem = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, timeout(ESPERA_MS)).send(mensagem.capture());
        return (String) mensagem.getValue().getContent();
    }

    private void chamarWebhook(String corpo, String assinatura, int statusEsperado) throws Exception {
        mockMvc.perform(post("/webhooks/orcamentos").contentType(MediaType.APPLICATION_JSON).content(corpo)
                        .header(WebhookOrcamentoController.HEADER_ASSINATURA, assinatura))
                .andExpect(status().is(statusEsperado));
    }

    private String statusDaOS() {
        return jdbcTemplate.queryForObject("select status from ordem_servico where id = ?", String.class, ordemServicoID);
    }

    private BigDecimal quantidadeReservada() {
        return jdbcTemplate.queryForObject("select quantidade_reservada from pecas_insumos where id = ?",
                BigDecimal.class, pecaID);
    }
}
