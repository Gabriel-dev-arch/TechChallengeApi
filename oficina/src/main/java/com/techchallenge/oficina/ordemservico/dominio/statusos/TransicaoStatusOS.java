package com.techchallenge.oficina.ordemservico.dominio.statusos;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.exception.TransicaoInvalidaException;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Uma etapa da máquina de estados: valida o status atual da OS e a leva ao próximo status. */
public abstract class TransicaoStatusOS {

    protected final OrdemServicoRepository repository;
    protected final ApplicationEventPublisher eventPublisher;

    protected TransicaoStatusOS(OrdemServicoRepository repository, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    public final OrdemServico aplicar(OrdemServico os) {
        validarStatus(os);
        return avancar(os);
    }

    protected abstract void validarStatus(OrdemServico os);

    protected abstract OrdemServico avancar(OrdemServico os);

    protected static void exigirStatus(OrdemServico os, StatusOS... permitidos) {
        if (Arrays.stream(permitidos).noneMatch(status -> status == os.getStatus())) {
            String esperado = Arrays.stream(permitidos)
                    .map(StatusOS::getDescricao)
                    .collect(Collectors.joining(" ou "));
            throw new TransicaoInvalidaException(
                    "Status inválido. A ordem de serviço deve estar com status " + esperado + ".");
        }
    }
}
