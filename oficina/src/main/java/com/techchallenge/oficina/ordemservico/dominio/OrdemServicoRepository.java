package com.techchallenge.oficina.ordemservico.dominio;

import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.shared.pagination.PageQuery;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrdemServicoRepository {

    Optional<OrdemServico> buscarParaFinalizar(UUID id);

    List<OrdemServico> findByVeiculoPlaca(String placa);

    List<OrdemServico> buscarPorPlaca(String placa);

    List<OrdemServico> buscarPorPlacaComOSEmAberto(String placa);

    List<OrdemServico> buscarPorStatus(StatusOS status, PageQuery query);

    Optional<OrdemServico> findById(UUID id);

    OrdemServico save(OrdemServico ordemServico);

    OrdemServico saveAndFlush(OrdemServico ordemServico);
}
