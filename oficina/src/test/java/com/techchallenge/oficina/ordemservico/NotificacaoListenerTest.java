package com.techchallenge.oficina.ordemservico;

import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class NotificacaoListenerTest {

    @Test
    void deveRegistrarNotificacaoDeMudancaDeStatusDaOS(CapturedOutput output) {
        OrdemServico os = new OrdemServico(StatusOS.APROVADA, BigDecimal.ZERO,
                List.of(), List.of(), List.of(), null, null, null, null);

        new NotificacaoListener().notificarMudancaDeStatus(new StatusOSAlteradoEvent(os));

        assertThat(output.getOut())
                .contains("Enviando notificação de alteração de status da OS")
                .contains("para o cliente: APROVADA");
    }
}
