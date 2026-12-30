package com.techchallenge.oficina.ordemservico.dominio.exception;

import com.techchallenge.oficina.shared.excecoes.RegraInvalidaException;

/** A notificação do webhook está assinada, mas o conteúdo não segue o formato esperado. Vira HTTP 400. */
public class NotificacaoInvalidaException extends RegraInvalidaException {

    public NotificacaoInvalidaException() {
        super("A notificação deve informar ordemServicoId (UUID) e decisao (APROVAR ou RECUSAR)");
    }
}
