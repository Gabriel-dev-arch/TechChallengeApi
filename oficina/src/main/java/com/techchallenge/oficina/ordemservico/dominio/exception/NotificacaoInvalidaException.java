package com.techchallenge.oficina.ordemservico.dominio.exception;

import com.techchallenge.oficina.shared.excecoes.RegraInvalidaException;

public class NotificacaoInvalidaException extends RegraInvalidaException {

    public NotificacaoInvalidaException() {
        super("A notificação deve informar ordemServicoId (UUID) e decisao (APROVAR ou RECUSAR)");
    }
}
