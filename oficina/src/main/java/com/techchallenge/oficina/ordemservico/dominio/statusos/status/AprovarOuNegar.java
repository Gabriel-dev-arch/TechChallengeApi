package com.techchallenge.oficina.ordemservico.dominio.statusos.status;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.dominio.statusos.TransicaoStatusOS;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.springframework.context.ApplicationEventPublisher;

/** Aprovada → Em execução, ou Negada → Finalizada. */
public class AprovarOuNegar extends TransicaoStatusOS {

    public AprovarOuNegar(OrdemServicoRepository repository, ApplicationEventPublisher eventPublisher) {
        super(repository, eventPublisher);
    }

    @Override
    protected void validarStatus(OrdemServico os) {
        exigirStatus(os, StatusOS.AGUARDANDO_APROVACAO);
    }

    @Override
    protected OrdemServico avancar(OrdemServico os) {
        OrdemServico ordemServico = null;

        if (StatusOS.APROVADA.equals(os.getStatus())) {
            ordemServico = os.atualizaStatus(StatusOS.EM_EXECUCAO);
        }
        if (StatusOS.NEGADA.equals(os.getStatus())) {
            ordemServico = os.atualizaStatus(StatusOS.FINALIZADA);
        }
        os.incluirDiagnostico();
        eventPublisher.publishEvent(new StatusOSAlteradoEvent(os));
        return repository.saveAndFlush(ordemServico);
    }
}
