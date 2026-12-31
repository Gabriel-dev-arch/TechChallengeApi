package com.techchallenge.oficina.ordemservico.notificacao;

import com.techchallenge.oficina.clientes.entidades.Cliente;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.ordemservico.orcamento.TokenDecisaoOrcamento;
import com.techchallenge.oficina.veiculos.entidades.Veiculo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class EmailStatusOSTest {

    private static final Pattern LINK = Pattern.compile(
            "href=\"https://oficina\\.example\\.com/public/orcamentos/decisao\\?token=([^&\"]+)&amp;acao=(\\w+)\"");

    private final TokenDecisaoOrcamento tokens =
            new TokenDecisaoOrcamento("segredo-do-link-com-pelo-menos-32-caracteres", 48);
    private final EmailStatusOS email = new EmailStatusOS(tokens, "https://oficina.example.com");

    @Test
    @DisplayName("Aguardando aprovação: leva o valor, os itens e os dois links com token válido")
    void deveLevarOrcamentoELinks() {
        OrdemServico os = criarOS(StatusOS.AGUARDANDO_APROVACAO, "Maria");

        String corpo = email.corpo(os);

        assertThat(email.assunto(os)).isEqualTo("Oficina - OS do veículo BRA2E19: Aguardando aprovação");
        assertThat(corpo).contains("Olá, Maria!", "Troca de óleo<br>Filtro", "1.234,50");
        Matcher links = LINK.matcher(corpo);
        for (String acao : List.of("aprovar", "recusar")) {
            assertThat(links.find()).isTrue();
            assertThat(tokens.validar(links.group(1))).isEqualTo(os.getId());
            assertThat(links.group(2)).isEqualTo(acao);
        }
    }

    @ParameterizedTest
    @EnumSource(value = StatusOS.class, names = "AGUARDANDO_APROVACAO", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Nos demais status, só avisa a mudança, sem links")
    void demaisStatusNaoLevamLinks(StatusOS status) {
        String corpo = email.corpo(criarOS(status, "Maria"));

        assertThat(corpo).contains(status.getDescricao()).doesNotContain("href", "token");
    }

    @Test
    @DisplayName("Texto digitado no cadastro não vira HTML no e-mail")
    void deveEscaparTextoDoCadastro() {
        assertThat(email.corpo(criarOS(StatusOS.EM_EXECUCAO, "<img src=x>")))
                .contains("&lt;img src=x&gt;").doesNotContain("<img");
    }

    private static OrdemServico criarOS(StatusOS status, String nome) {
        Cliente cliente = new Cliente(nome, "Silva", "maria@email.com", "52998224725", null);
        Veiculo veiculo = new Veiculo("BRA2E19", "Chevrolet", "Onix", 2022, cliente);
        OrdemServico os = new OrdemServico(status, new BigDecimal("1234.50"), List.of(), List.of(), List.of(),
                "Troca de óleo\nFiltro", veiculo, cliente, null);
        ReflectionTestUtils.setField(os, "id", UUID.randomUUID());
        return os;
    }
}
