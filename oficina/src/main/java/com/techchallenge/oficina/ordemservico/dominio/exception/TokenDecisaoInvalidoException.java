package com.techchallenge.oficina.ordemservico.dominio.exception;

import com.techchallenge.oficina.shared.excecoes.RegraInvalidaException;

public class TokenDecisaoInvalidoException extends RegraInvalidaException {

    public TokenDecisaoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
