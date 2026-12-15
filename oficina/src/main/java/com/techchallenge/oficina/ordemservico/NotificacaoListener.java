package com.techchallenge.oficina.ordemservico;

import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class NotificacaoListener {

    private static final Logger LOG = LoggerFactory.getLogger(NotificacaoListener.class);

    @EventListener
    public void notificarMudancaDeStatus(StatusOSAlteradoEvent evento) {
        OrdemServico os = evento.ordemServico();
        LOG.info("Enviando notificação de alteração de status da OS {} para o cliente: {}", os.getId(), os.getStatus());
    }
}
