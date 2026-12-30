package com.techchallenge.oficina.pecasinsumos.infrastructure.persistence;

import com.techchallenge.oficina.pecasinsumos.dominio.PecaInsumoRepository;
import com.techchallenge.oficina.pecasinsumos.dominio.TipoItem;
import com.techchallenge.oficina.pecasinsumos.entidades.PecaInsumo;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PecaInsumoJpaRepository extends JpaRepository<PecaInsumo, UUID>, PecaInsumoRepository {

    @Override
    Optional<PecaInsumo> findById(UUID id);

    @Override
    List<PecaInsumo> findAllById(Iterable<UUID> ids);

    @Override
    PecaInsumo saveAndFlush(PecaInsumo pecaInsumo);

    @Override
    boolean existsByCodigoAndAtivoTrue(String codigo);

    @Override
    boolean existsByCodigoAndAtivoTrueAndIdNot(String codigo, UUID id);

    @Query("""
        SELECT p FROM PecaInsumo p
        WHERE p.ativo = true
          AND (:tipo IS NULL OR p.tipo = :tipo)
          AND LOWER(p.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
        """)
    Page<PecaInsumo> listarAtivos(@Param("tipo") TipoItem tipo,
                                  @Param("nome") String nome,
                                  Pageable pageable);

    @Override
    default PageResult<PecaInsumo> listarAtivos(TipoItem tipo, String nome, PageQuery query) {
        Page<PecaInsumo> page = listarAtivos(tipo, nome,
                PageRequest.of(query.page(), query.size(), Sort.by("nome")));
        return new PageResult<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
