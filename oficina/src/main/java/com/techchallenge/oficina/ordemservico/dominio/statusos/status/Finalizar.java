package com.techchallenge.oficina.ordemservico.dominio.statusos.status;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.dominio.statusos.TransicaoStatusOS;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.springframework.context.ApplicationEventPublisher;

/** Finalizada → Entregue (a validação também aceita uma OS Em execução). */
public class Finalizar extends TransicaoStatusOS {

    public Finalizar(OrdemServicoRepository repository, ApplicationEventPublisher eventPublisher) {
        super(repository, eventPublisher);
    }

    @Override
    protected void validarStatus(OrdemServico os) {
        exigirStatus(os, StatusOS.EM_EXECUCAO, StatusOS.FINALIZADA);
    }

    @Override
    protected OrdemServico avancar(OrdemServico os) {
        OrdemServico ordemServico = os.atualizaStatus(StatusOS.ENTREGUE);
        eventPublisher.publishEvent(new StatusOSAlteradoEvent(os));
        return repository.saveAndFlush(ordemServico);
    }
}
