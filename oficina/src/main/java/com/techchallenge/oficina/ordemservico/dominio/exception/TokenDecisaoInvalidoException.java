package com.techchallenge.oficina.ordemservico.dominio.exception;

import com.techchallenge.oficina.shared.excecoes.RegraInvalidaException;

/** O token do link de aprovação foi alterado, está incompleto ou expirou. Vira HTTP 400. */
public class TokenDecisaoInvalidoException extends RegraInvalidaException {

    public TokenDecisaoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
