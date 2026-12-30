package com.techchallenge.oficina.ordemservico.orcamento;

import java.util.UUID;

public record NotificacaoOrcamentoRequest(UUID ordemServicoId, Decisao decisao) {

    boolean incompleta() {
        return ordemServicoId == null || decisao == null;
    }
}
