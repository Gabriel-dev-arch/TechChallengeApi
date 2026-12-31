package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.entidades.StatusOS;

public enum Decisao {

    APROVAR(StatusOS.APROVADA),
    RECUSAR(StatusOS.NEGADA);

    private final StatusOS statusResultante;

    Decisao(StatusOS statusResultante) {
        this.statusResultante = statusResultante;
    }

    public StatusOS statusResultante() {
        return statusResultante;
    }
}
