package com.techchallenge.oficina.ordemservico.dominio.eventos;

import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;

/** Publicado sempre que uma etapa da máquina de estados muda o status da OS. */
public record StatusOSAlteradoEvent(OrdemServico ordemServico) {
}
