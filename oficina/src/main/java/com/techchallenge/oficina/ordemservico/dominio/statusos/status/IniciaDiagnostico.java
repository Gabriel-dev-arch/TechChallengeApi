package com.techchallenge.oficina.ordemservico.dominio.statusos.status;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.dominio.statusos.TransicaoStatusOS;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.springframework.context.ApplicationEventPublisher;

/** Recebida → Em diagnóstico. */
public class IniciaDiagnostico extends TransicaoStatusOS {

    public IniciaDiagnostico(OrdemServicoRepository repository, ApplicationEventPublisher eventPublisher) {
        super(repository, eventPublisher);
    }

    @Override
    protected void validarStatus(OrdemServico os) {
        exigirStatus(os, StatusOS.RECEBIDA);
    }

    @Override
    protected OrdemServico avancar(OrdemServico os) {
        OrdemServico ordemServico = os.atualizaStatus(StatusOS.EM_DIAGNOSTICO);
        eventPublisher.publishEvent(new StatusOSAlteradoEvent(os));
        return repository.save(ordemServico);
    }
}
