package com.techchallenge.oficina.ordemservico.orcamento;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Assina textos com HMAC-SHA256: só quem tem o segredo consegue gerar ou conferir a assinatura. */
public class AssinaturaHmac {

    private static final String ALGORITMO = "HmacSHA256";
    private static final int TAMANHO_MINIMO_DO_SEGREDO = 32;

    private final SecretKey chave;

    public AssinaturaHmac(String segredo, String nomeDaVariavel) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < TAMANHO_MINIMO_DO_SEGREDO) {
            throw new IllegalStateException(nomeDaVariavel + " deve ter pelo menos 32 caracteres");
        }
        this.chave = new SecretKeySpec(bytes, ALGORITMO);
    }

    public String assinar(String conteudo) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(chave);
            byte[] assinatura = mac.doFinal(conteudo.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(assinatura);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível calcular a assinatura", e);
        }
    }

    /** Refaz a assinatura e compara em tempo constante, sem dar pistas a quem tenta adivinhar. */
    public boolean confere(String conteudo, String assinatura) {
        return assinatura != null && MessageDigest.isEqual(
                assinar(conteudo).getBytes(StandardCharsets.UTF_8),
                assinatura.getBytes(StandardCharsets.UTF_8));
    }
}
