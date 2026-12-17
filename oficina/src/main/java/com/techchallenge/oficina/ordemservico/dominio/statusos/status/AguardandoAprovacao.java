package com.techchallenge.oficina.ordemservico.dominio.statusos.status;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.dominio.statusos.TransicaoStatusOS;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.springframework.context.ApplicationEventPublisher;

/** Em diagnóstico → Aguardando aprovação. */
public class AguardandoAprovacao extends TransicaoStatusOS {

    public AguardandoAprovacao(OrdemServicoRepository repository, ApplicationEventPublisher eventPublisher) {
        super(repository, eventPublisher);
    }

    @Override
    protected void validarStatus(OrdemServico os) {
        exigirStatus(os, StatusOS.EM_DIAGNOSTICO);
    }

    @Override
    protected OrdemServico avancar(OrdemServico os) {
        OrdemServico ordemServico = os.atualizaStatus(StatusOS.AGUARDANDO_APROVACAO);
        eventPublisher.publishEvent(new StatusOSAlteradoEvent(os));
        return repository.saveAndFlush(ordemServico);
    }
}
