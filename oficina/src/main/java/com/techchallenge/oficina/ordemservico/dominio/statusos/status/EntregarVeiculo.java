package com.techchallenge.oficina.ordemservico.dominio.statusos.status;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.dominio.statusos.TransicaoStatusOS;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.springframework.context.ApplicationEventPublisher;

/** Entregue → Entregue: confirma a entrega de uma OS que já está com status Entregue. */
public class EntregarVeiculo extends TransicaoStatusOS {

    public EntregarVeiculo(OrdemServicoRepository repository, ApplicationEventPublisher eventPublisher) {
        super(repository, eventPublisher);
    }

    @Override
    protected void validarStatus(OrdemServico os) {
        exigirStatus(os, StatusOS.ENTREGUE);
    }

    @Override
    protected OrdemServico avancar(OrdemServico os) {
        OrdemServico ordemServico = os.atualizaStatus(StatusOS.ENTREGUE);
        eventPublisher.publishEvent(new StatusOSAlteradoEvent(os));
        return repository.save(ordemServico);
    }
}
