package com.techchallenge.oficina.ordemservico.dominio.exception;

public class AssinaturaInvalidaException extends RuntimeException {

    public AssinaturaInvalidaException() {
        super("Assinatura da notificação ausente ou inválida");
    }
}
