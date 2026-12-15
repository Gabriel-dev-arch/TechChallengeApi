package com.techchallenge.oficina.ordemservico.cadastrar.request;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemQuantidade(
        UUID itens,
        BigDecimal quantidade){
}
