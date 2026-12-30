package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.dominio.exception.TokenDecisaoInvalidoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Token do link enviado por e-mail, no formato {@code idDaOS.expiraEm.assinatura}. */
@Component
public class TokenDecisaoOrcamento {

    private static final String SEPARADOR = ".";

    private final AssinaturaHmac assinaturaHmac;
    private final Duration validade;

    public TokenDecisaoOrcamento(@Value("${seguranca.orcamento.token-secret}") String segredo,
                                 @Value("${seguranca.orcamento.token-validade-horas}") long validadeHoras) {
        this.assinaturaHmac = new AssinaturaHmac(segredo, "ORCAMENTO_TOKEN_SECRET");
        this.validade = Duration.ofHours(validadeHoras);
    }

    public String gerar(UUID ordemServicoID) {
        long expiraEm = Instant.now().plus(validade).getEpochSecond();
        String conteudo = ordemServicoID + SEPARADOR + expiraEm;
        return conteudo + SEPARADOR + assinaturaHmac.assinar(conteudo);
    }

    /** Confere a assinatura e a validade e devolve o id da OS a que o token pertence. */
    public UUID validar(String token) {
        String[] partes = token == null ? new String[0] : token.split("\\.");
        if (partes.length != 3) {
            throw new TokenDecisaoInvalidoException("O link de aprovação é inválido");
        }
        String conteudo = partes[0] + SEPARADOR + partes[1];
        if (!assinaturaHmac.confere(conteudo, partes[2])) {
            throw new TokenDecisaoInvalidoException("O link de aprovação é inválido");
        }
        // só depois da assinatura conferida o conteúdo é confiável
        Instant expiraEm = Instant.ofEpochSecond(Long.parseLong(partes[1]));
        if (Instant.now().isAfter(expiraEm)) {
            throw new TokenDecisaoInvalidoException("O link de aprovação expirou");
        }
        return UUID.fromString(partes[0]);
    }
}
