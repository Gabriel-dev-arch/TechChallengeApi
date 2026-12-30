package com.techchallenge.oficina.pecasinsumos.dominio;

import com.techchallenge.oficina.pecasinsumos.entidades.PecaInsumo;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PecaInsumoRepository {

    boolean existsByCodigoAndAtivoTrue(String codigo);

    boolean existsByCodigoAndAtivoTrueAndIdNot(String codigo, UUID id);

    PageResult<PecaInsumo> listarAtivos(TipoItem tipo, String nome, PageQuery query);

    Optional<PecaInsumo> findById(UUID id);

    List<PecaInsumo> findAllById(Iterable<UUID> ids);

    PecaInsumo saveAndFlush(PecaInsumo pecaInsumo);
}
