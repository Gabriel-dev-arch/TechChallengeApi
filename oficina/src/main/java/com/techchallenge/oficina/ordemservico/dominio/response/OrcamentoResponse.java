package com.techchallenge.oficina.ordemservico.dominio.response;

import com.techchallenge.oficina.ordemservico.entidades.StatusOS;

import java.math.BigDecimal;

public record OrcamentoResponse(
        BigDecimal total,
        String status) {

    public static OrcamentoResponse from(BigDecimal valorOrcamento, StatusOS status) {

        return new OrcamentoResponse(valorOrcamento, status.getDescricao());
    }
}