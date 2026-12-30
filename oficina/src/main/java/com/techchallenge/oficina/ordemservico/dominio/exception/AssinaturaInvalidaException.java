package com.techchallenge.oficina.ordemservico.dominio.exception;

/** A notificação do webhook veio sem assinatura ou com uma assinatura que não confere. Vira HTTP 401. */
public class AssinaturaInvalidaException extends RuntimeException {

    public AssinaturaInvalidaException() {
        super("Assinatura da notificação ausente ou inválida");
    }
}
