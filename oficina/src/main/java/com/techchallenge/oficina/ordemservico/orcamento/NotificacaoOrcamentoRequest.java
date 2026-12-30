package com.techchallenge.oficina.ordemservico.orcamento;

import java.util.UUID;

/** Corpo enviado pelo sistema externo quando o cliente decide sobre o orçamento. */
public record NotificacaoOrcamentoRequest(UUID ordemServicoId, Decisao decisao) {

    boolean incompleta() {
        return ordemServicoId == null || decisao == null;
    }
}
