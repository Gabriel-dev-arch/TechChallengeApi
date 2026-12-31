package com.techchallenge.oficina.ordemservico.notificacao;

import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.ordemservico.orcamento.TokenDecisaoOrcamento;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

@Component
public class EmailStatusOS {

    private static final String MODELO = """
            <p>Olá, %s!</p>
            <p>A ordem de serviço do veículo <strong>%s</strong> agora está com o status <strong>%s</strong>.</p>
            %s<p>Número da OS: %s</p>
            """;

    private static final String ORCAMENTO = """
            <p>Serviços e peças:<br>%1$s</p>
            <p>Valor do orçamento: <strong>%2$s</strong></p>
            <p><a href="%3$s&amp;acao=aprovar">Aprovar orçamento</a> | <a href="%3$s&amp;acao=recusar">Recusar orçamento</a></p>
            """;

    private final TokenDecisaoOrcamento tokenDecisaoOrcamento;
    private final String urlPublica;

    public EmailStatusOS(TokenDecisaoOrcamento tokenDecisaoOrcamento,
                         @Value("${oficina.url-publica}") String urlPublica) {
        this.tokenDecisaoOrcamento = tokenDecisaoOrcamento;
        this.urlPublica = urlPublica;
    }

    public String assunto(OrdemServico os) {
        return "Oficina - OS do veículo " + os.getVeiculo().getPlaca() + ": " + os.getStatus().getDescricao();
    }

    public String corpo(OrdemServico os) {
        return MODELO.formatted(
                escapar(os.getCliente().getFirstName()),
                escapar(os.getVeiculo().getPlaca()),
                os.getStatus().getDescricao(),
                os.getStatus() == StatusOS.AGUARDANDO_APROVACAO ? orcamento(os) : "",
                os.getId());
    }

    private String orcamento(OrdemServico os) {
        BigDecimal valor = Objects.requireNonNullElse(os.getOrcamento(), BigDecimal.ZERO);
        String itens = Objects.requireNonNullElse(os.getDiagnostico(), "").strip();
        return ORCAMENTO.formatted(
                escapar(itens).replace("\n", "<br>"),
                NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(valor),
                urlPublica + "/public/orcamentos/decisao?token=" + tokenDecisaoOrcamento.gerar(os.getId()));
    }

    private static String escapar(String texto) {
        return HtmlUtils.htmlEscape(texto, "UTF-8");
    }
}
