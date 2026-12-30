package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.dominio.exception.OrdemServicoNaoEncontradaException;
import com.techchallenge.oficina.ordemservico.dominio.exception.TransicaoInvalidaException;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class DecidirOrcamentoService {

    private final OrdemServicoRepository ordemServicoRepository;
    private final ApplicationEventPublisher eventPublisher;

    public DecidirOrcamentoService(OrdemServicoRepository ordemServicoRepository, ApplicationEventPublisher eventPublisher) {
        this.ordemServicoRepository = ordemServicoRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void decidir(UUID ordemServicoID, Decisao decisao) {
        OrdemServico ordemServico = ordemServicoRepository.findById(ordemServicoID)
                .orElseThrow(() -> new OrdemServicoNaoEncontradaException(ordemServicoID));

        if (ordemServico.getStatus() == decisao.statusResultante()) {
            return;
        }
        if (ordemServico.getStatus() != StatusOS.AGUARDANDO_APROVACAO) {
            throw new TransicaoInvalidaException("A ordem de serviço deve estar aguardando aprovação");
        }
        if (decisao == Decisao.RECUSAR) {
            ordemServico.liberarReservas();
        }

        ordemServicoRepository.saveAndFlush(ordemServico.atualizaStatus(decisao.statusResultante()));
        eventPublisher.publishEvent(new StatusOSAlteradoEvent(ordemServico));
    }
}
