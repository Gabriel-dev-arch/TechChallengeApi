package com.techchallenge.oficina.ordemservico.orcamento;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

public class AssinaturaHmac {

    private static final String ALGORITMO = "HmacSHA256";

    private final SecretKey chave;

    public AssinaturaHmac(String segredo, String nomeDaVariavel) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException(nomeDaVariavel + " deve ter pelo menos 32 caracteres");
        }
        this.chave = new SecretKeySpec(bytes, ALGORITMO);
    }

    public String assinar(String conteudo) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(chave);
            return HexFormat.of().formatHex(mac.doFinal(conteudo.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível calcular a assinatura", e);
        }
    }

    public boolean confere(String conteudo, String assinatura) {
        // isEqual compara em tempo constante, o equals não
        return assinatura != null && MessageDigest.isEqual(assinar(conteudo).getBytes(), assinatura.getBytes());
    }
}
