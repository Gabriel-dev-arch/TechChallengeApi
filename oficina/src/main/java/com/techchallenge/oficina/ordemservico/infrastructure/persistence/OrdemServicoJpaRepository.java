package com.techchallenge.oficina.ordemservico.infrastructure.persistence;

import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrdemServicoJpaRepository extends JpaRepository<OrdemServico, UUID>, OrdemServicoRepository {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT os FROM OrdemServico os WHERE os.id = :id")
    Optional<OrdemServico> buscarParaFinalizar(@Param("id") UUID id);

    @Override
    Optional<OrdemServico> findById(UUID id);

    @Override
    OrdemServico save(OrdemServico ordemServico);

    @Override
    OrdemServico saveAndFlush(OrdemServico ordemServico);

    @Override
    List<OrdemServico> findByVeiculoPlaca(String placa);

    @Override
    @Query("SELECT os FROM OrdemServico os WHERE os.veiculo.placa = :placa AND os.status NOT IN (" +
            "com.techchallenge.oficina.ordemservico.entidades.StatusOS.ENTREGUE)")
    List<OrdemServico> buscarPorPlaca(@Param("placa") String placa);

    @Override
    @Query("SELECT os FROM OrdemServico os WHERE os.veiculo.placa = :placa AND os.status NOT IN (" +
            "com.techchallenge.oficina.ordemservico.entidades.StatusOS.ENTREGUE, " +
            "com.techchallenge.oficina.ordemservico.entidades.StatusOS.FINALIZADA)")
    List<OrdemServico> buscarPorPlacaComOSEmAberto(@Param("placa") String placa);

    @Query("SELECT os FROM OrdemServico os WHERE os.status = :status")
    List<OrdemServico> buscarPorStatusPaginado(@Param("status") StatusOS status, Pageable pageable);

    @Override
    default List<OrdemServico> buscarPorStatus(StatusOS status, PageQuery query) {
        return buscarPorStatusPaginado(status,
                PageRequest.of(query.page(), query.size(), Sort.by("createdAt")));
    }
}
