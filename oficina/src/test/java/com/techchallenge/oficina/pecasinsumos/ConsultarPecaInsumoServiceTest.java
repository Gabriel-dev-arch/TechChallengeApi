package com.techchallenge.oficina.pecasinsumos;

import com.techchallenge.oficina.pecasinsumos.consultar.ConsultarPecaInsumoService;
import com.techchallenge.oficina.pecasinsumos.dominio.PecaInsumoRepository;
import com.techchallenge.oficina.pecasinsumos.dominio.TipoItem;
import com.techchallenge.oficina.pecasinsumos.dominio.UnidadeMedida;
import com.techchallenge.oficina.pecasinsumos.entidades.PecaInsumo;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarPecaInsumoServiceTest {

    @Mock
    private PecaInsumoRepository repository;

    @InjectMocks
    private ConsultarPecaInsumoService service;

    @Test
    void listaItensMantendoMetadadosDaPagina() {
        PageQuery query = new PageQuery(1, 15);
        PecaInsumo item = new PecaInsumo(TipoItem.PECA, "FILTRO", "Filtro", null,
                UnidadeMedida.UN, BigDecimal.TEN, BigDecimal.ONE);
        when(repository.listarAtivos(TipoItem.PECA, "filtro", query))
                .thenReturn(new PageResult<>(List.of(item), 1, 15, 26));

        var result = service.listar(TipoItem.PECA, " filtro ", query);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().getFirst().nome()).isEqualTo("Filtro");
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(15);
        assertThat(result.totalElements()).isEqualTo(26);
        verify(repository).listarAtivos(TipoItem.PECA, "filtro", query);
    }
}
