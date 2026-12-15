package com.techchallenge.oficina.ordemservico.dominio.statusos;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.exception.TransicaoInvalidaException;
import com.techchallenge.oficina.ordemservico.dominio.statusos.status.AguardandoAprovacao;
import com.techchallenge.oficina.ordemservico.dominio.statusos.status.Aprovada;
import com.techchallenge.oficina.ordemservico.dominio.statusos.status.AprovarOuNegar;
import com.techchallenge.oficina.ordemservico.dominio.statusos.status.EntregarVeiculo;
import com.techchallenge.oficina.ordemservico.dominio.statusos.status.ExecutarServico;
import com.techchallenge.oficina.ordemservico.dominio.statusos.status.Finalizar;
import com.techchallenge.oficina.ordemservico.dominio.statusos.status.IniciaDiagnostico;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class EstadosOS {

    private final OrdemServicoRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    public EstadosOS(OrdemServicoRepository repository, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    /** Avança a OS para o próximo status, a partir do status atual. */
    public TransicaoStatusOS executa(OrdemServico os) {
        if (os.getStatus() == StatusOS.APROVADA) {
            return aplicar(new Aprovada(repository, eventPublisher), os);
        }
        return executa(os, os.getStatus());
    }

    public TransicaoStatusOS executa(OrdemServico os, StatusOS etapa) {
        TransicaoStatusOS transicao = switch (etapa) {
            case RECEBIDA -> new IniciaDiagnostico(repository, eventPublisher);
            case EM_DIAGNOSTICO -> new AguardandoAprovacao(repository, eventPublisher);
            case AGUARDANDO_APROVACAO -> throw new TransicaoInvalidaException(
                    "A ordem de serviço aguarda a aprovação do cliente e não tem uma próxima etapa a executar.");
            case APROVADA, NEGADA -> new AprovarOuNegar(repository, eventPublisher);
            case EM_EXECUCAO -> new ExecutarServico(repository, eventPublisher);
            case FINALIZADA -> new Finalizar(repository, eventPublisher);
            case ENTREGUE -> new EntregarVeiculo(repository, eventPublisher);
        };
        return aplicar(transicao, os);
    }

    private static TransicaoStatusOS aplicar(TransicaoStatusOS transicao, OrdemServico os) {
        transicao.aplicar(os);
        return transicao;
    }
}
