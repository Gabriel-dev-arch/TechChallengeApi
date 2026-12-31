package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.dominio.exception.TokenDecisaoInvalidoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Formato: idDaOS.expiraEm.assinatura */
@Component
public class TokenDecisaoOrcamento {

    private final AssinaturaHmac assinaturaHmac;
    private final Duration validade;

    public TokenDecisaoOrcamento(@Value("${seguranca.orcamento.token-secret}") String segredo,
                                 @Value("${seguranca.orcamento.token-validade-horas}") long validadeHoras) {
        this.assinaturaHmac = new AssinaturaHmac(segredo, "ORCAMENTO_TOKEN_SECRET");
        this.validade = Duration.ofHours(validadeHoras);
    }

    public String gerar(UUID ordemServicoID) {
        long expiraEm = Instant.now().plus(validade).getEpochSecond();
        String conteudo = ordemServicoID + "." + expiraEm;
        return conteudo + "." + assinaturaHmac.assinar(conteudo);
    }

    public UUID validar(String token) {
        String[] partes = token == null ? new String[0] : token.split("\\.");
        if (partes.length != 3 || !assinaturaHmac.confere(partes[0] + "." + partes[1], partes[2])) {
            throw new TokenDecisaoInvalidoException("O link de aprovação é inválido");
        }
        if (Instant.now().isAfter(Instant.ofEpochSecond(Long.parseLong(partes[1])))) {
            throw new TokenDecisaoInvalidoException("O link de aprovação expirou");
        }
        return UUID.fromString(partes[0]);
    }
}
