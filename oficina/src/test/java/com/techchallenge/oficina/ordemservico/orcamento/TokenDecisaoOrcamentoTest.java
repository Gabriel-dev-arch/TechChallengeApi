package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.dominio.exception.TokenDecisaoInvalidoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenDecisaoOrcamentoTest {

    private static final String SEGREDO = "segredo-de-teste-com-pelo-menos-32-caracteres";
    private static final String OUTRO_SEGREDO = "outro-segredo-de-teste-com-mais-de-32-caracteres";

    private final TokenDecisaoOrcamento tokens = new TokenDecisaoOrcamento(SEGREDO, 48);
    private final UUID ordemServicoID = UUID.randomUUID();

    @Test
    @DisplayName("Token válido devolve o id da OS")
    void deveValidarTokenGerado() {
        assertThat(tokens.validar(tokens.gerar(ordemServicoID))).isEqualTo(ordemServicoID);
    }

    @Test
    @DisplayName("Token vencido é rejeitado")
    void deveRejeitarTokenExpirado() {
        String vencido = new TokenDecisaoOrcamento(SEGREDO, -1).gerar(ordemServicoID); // venceu há uma hora

        assertThatThrownBy(() -> tokens.validar(vencido))
                .isInstanceOf(TokenDecisaoInvalidoException.class)
                .hasMessageContaining("expirou");
    }

    @Test
    @DisplayName("Trocar o id da OS invalida o token")
    void deveRejeitarTokenComOutraOS() {
        String adulterado = tokens.gerar(ordemServicoID)
                .replace(ordemServicoID.toString(), UUID.randomUUID().toString());

        assertThatThrownBy(() -> tokens.validar(adulterado))
                .isInstanceOf(TokenDecisaoInvalidoException.class)
                .hasMessageContaining("inválido");
    }

    @Test
    @DisplayName("Esticar a validade invalida o token")
    void deveRejeitarTokenComValidadeAlterada() {
        String[] partes = tokens.gerar(ordemServicoID).split("\\.");
        String adulterado = partes[0] + "." + (Long.parseLong(partes[1]) + 3600) + "." + partes[2];

        assertThatThrownBy(() -> tokens.validar(adulterado))
                .isInstanceOf(TokenDecisaoInvalidoException.class)
                .hasMessageContaining("inválido");
    }

    @Test
    @DisplayName("Token assinado com outro segredo é rejeitado")
    void deveRejeitarTokenDeOutroSegredo() {
        String deOutroSegredo = new TokenDecisaoOrcamento(OUTRO_SEGREDO, 48).gerar(ordemServicoID);

        assertThatThrownBy(() -> tokens.validar(deOutroSegredo))
                .isInstanceOf(TokenDecisaoInvalidoException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "qualquer-coisa", "a.b", "a.b.c", "a.b.c.d", "..."})
    @DisplayName("Texto fora do formato é rejeitado")
    void deveRejeitarTokenMalFormado(String token) {
        assertThatThrownBy(() -> tokens.validar(token))
                .isInstanceOf(TokenDecisaoInvalidoException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "curto"})
    @DisplayName("Segredo vazio ou curto impede a aplicação de subir")
    void deveExigirSegredoForte(String segredo) {
        assertThatThrownBy(() -> new TokenDecisaoOrcamento(segredo, 48))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ORCAMENTO_TOKEN_SECRET");
    }
}
