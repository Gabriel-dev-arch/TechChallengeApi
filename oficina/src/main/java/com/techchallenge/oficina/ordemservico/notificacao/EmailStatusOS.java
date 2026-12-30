package com.techchallenge.oficina.ordemservico.notificacao;

import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.ordemservico.orcamento.TokenDecisaoOrcamento;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

/** Monta o e-mail de mudança de status. Aguardando aprovação, inclui o orçamento e os links de decisão. */
@Component
public class EmailStatusOS {

    private static final Locale BRASIL = Locale.of("pt", "BR");

    private static final String MODELO = """
            <p>Olá, %s!</p>
            <p>A ordem de serviço do veículo <strong>%s</strong> agora está com o status <strong>%s</strong>.</p>
            %s<p>Número da OS: %s</p>
            """;

    private static final String ORCAMENTO = """
            <p>Serviços e peças:<br>%s</p>
            <p>Valor do orçamento: <strong>%s</strong></p>
            <p><a href="%s">Aprovar orçamento</a> | <a href="%s">Recusar orçamento</a></p>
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
                escapar(os.getStatus().getDescricao()),
                os.getStatus() == StatusOS.AGUARDANDO_APROVACAO ? orcamento(os) : "",
                os.getId());
    }

    private String orcamento(OrdemServico os) {
        String token = tokenDecisaoOrcamento.gerar(os.getId());
        BigDecimal valor = Objects.requireNonNullElse(os.getOrcamento(), BigDecimal.ZERO);
        return ORCAMENTO.formatted(
                escapar(Objects.requireNonNullElse(os.getDiagnostico(), "")).strip().replace("\n", "<br>"),
                NumberFormat.getCurrencyInstance(BRASIL).format(valor),
                escapar(link(token, "aprovar")),
                escapar(link(token, "recusar")));
    }

    private String link(String token, String acao) {
        return UriComponentsBuilder.fromUriString(urlPublica)
                .path("/public/orcamentos/decisao")
                .queryParam("token", token)
                .queryParam("acao", acao)
                .toUriString();
    }

    private static String escapar(String texto) {
        return HtmlUtils.htmlEscape(texto, "UTF-8");
    }
}
