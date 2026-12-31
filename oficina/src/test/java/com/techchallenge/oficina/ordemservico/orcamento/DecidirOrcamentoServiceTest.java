package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.cadastrar.request.ItemQuantidade;
import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.dominio.exception.OrdemServicoNaoEncontradaException;
import com.techchallenge.oficina.ordemservico.dominio.exception.TransicaoInvalidaException;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.pecasinsumos.dominio.TipoItem;
import com.techchallenge.oficina.pecasinsumos.dominio.UnidadeMedida;
import com.techchallenge.oficina.pecasinsumos.entidades.PecaInsumo;
import com.techchallenge.oficina.shared.persistence.BaseEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DecidirOrcamentoServiceTest {

    @Mock
    private OrdemServicoRepository ordemServicoRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private DecidirOrcamentoService service;

    private final UUID ordemServicoID = UUID.randomUUID();

    @Test
    @DisplayName("Aprovar muda a OS para Aprovada e publica o evento de status")
    void deveAprovarOrcamento() {
        OrdemServico ordemServico = dadaUmaOS(StatusOS.AGUARDANDO_APROVACAO);

        service.decidir(ordemServicoID, Decisao.APROVAR);

        assertThat(ordemServico.getStatus()).isEqualTo(StatusOS.APROVADA);
        verify(ordemServicoRepository).saveAndFlush(ordemServico);
        verify(eventPublisher).publishEvent(new StatusOSAlteradoEvent(ordemServico));
    }

    @Test
    @DisplayName("Recusar muda a OS para Negada e publica o evento de status")
    void deveRecusarOrcamento() {
        OrdemServico ordemServico = dadaUmaOS(StatusOS.AGUARDANDO_APROVACAO);

        service.decidir(ordemServicoID, Decisao.RECUSAR);

        assertThat(ordemServico.getStatus()).isEqualTo(StatusOS.NEGADA);
        verify(ordemServicoRepository).saveAndFlush(ordemServico);
        verify(eventPublisher).publishEvent(new StatusOSAlteradoEvent(ordemServico));
    }

    @Test
    @DisplayName("Recusar devolve ao estoque as peças reservadas")
    void recusaDeveLiberarReservas() throws ReflectiveOperationException {
        PecaInsumo peca = criarPeca();
        dadaUmaOSComPecaReservada(peca);
        assertThat(peca.getQuantidadeReservada()).isEqualByComparingTo("2");

        service.decidir(ordemServicoID, Decisao.RECUSAR);

        assertThat(peca.getQuantidadeReservada()).isZero();
    }

    @Test
    @DisplayName("Aprovar mantém as peças reservadas")
    void aprovacaoDeveManterReservas() throws ReflectiveOperationException {
        PecaInsumo peca = criarPeca();
        dadaUmaOSComPecaReservada(peca);

        service.decidir(ordemServicoID, Decisao.APROVAR);

        assertThat(peca.getQuantidadeReservada()).isEqualByComparingTo("2");
    }

    @ParameterizedTest
    @EnumSource(Decisao.class)
    @DisplayName("A mesma decisão chegando de novo não muda nada")
    void deveIgnorarDecisaoRepetida(Decisao decisao) {
        OrdemServico ordemServico = dadaUmaOS(decisao.statusResultante());

        service.decidir(ordemServicoID, decisao);

        assertThat(ordemServico.getStatus()).isEqualTo(decisao.statusResultante());
        verificarQueNadaMudou();
    }

    @Test
    @DisplayName("Não recusa um orçamento já aprovado")
    void naoDeveRecusarOrcamentoJaAprovado() {
        OrdemServico ordemServico = dadaUmaOS(StatusOS.APROVADA);

        assertThatThrownBy(() -> service.decidir(ordemServicoID, Decisao.RECUSAR))
                .isInstanceOf(TransicaoInvalidaException.class);

        assertThat(ordemServico.getStatus()).isEqualTo(StatusOS.APROVADA);
        verificarQueNadaMudou();
    }

    @Test
    @DisplayName("Não aprova um orçamento já recusado")
    void naoDeveAprovarOrcamentoJaRecusado() {
        OrdemServico ordemServico = dadaUmaOS(StatusOS.NEGADA);

        assertThatThrownBy(() -> service.decidir(ordemServicoID, Decisao.APROVAR))
                .isInstanceOf(TransicaoInvalidaException.class);

        assertThat(ordemServico.getStatus()).isEqualTo(StatusOS.NEGADA);
        verificarQueNadaMudou();
    }

    @ParameterizedTest
    @EnumSource(value = StatusOS.class, names = {"RECEBIDA", "EM_DIAGNOSTICO", "EM_EXECUCAO", "FINALIZADA", "ENTREGUE"})
    @DisplayName("Só decide orçamento de OS aguardando aprovação")
    void naoDeveDecidirForaDaEtapaDeAprovacao(StatusOS status) {
        OrdemServico ordemServico = dadaUmaOS(status);

        assertThatThrownBy(() -> service.decidir(ordemServicoID, Decisao.APROVAR))
                .isInstanceOf(TransicaoInvalidaException.class);
        assertThatThrownBy(() -> service.decidir(ordemServicoID, Decisao.RECUSAR))
                .isInstanceOf(TransicaoInvalidaException.class);

        assertThat(ordemServico.getStatus()).isEqualTo(status);
        verificarQueNadaMudou();
    }

    @Test
    @DisplayName("OS inexistente gera erro de não encontrada")
    void deveFalharParaOSInexistente() {
        when(ordemServicoRepository.findById(ordemServicoID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.decidir(ordemServicoID, Decisao.APROVAR))
                .isInstanceOf(OrdemServicoNaoEncontradaException.class);

        verificarQueNadaMudou();
    }

    private OrdemServico dadaUmaOS(StatusOS status) {
        OrdemServico ordemServico = new OrdemServico(status, BigDecimal.ZERO, List.of(), List.of(), List.of(),
                "Diagnóstico", null, null, null);
        when(ordemServicoRepository.findById(ordemServicoID)).thenReturn(Optional.of(ordemServico));
        return ordemServico;
    }

    private void dadaUmaOSComPecaReservada(PecaInsumo peca) {
        OrdemServico ordemServico = dadaUmaOS(StatusOS.RECEBIDA);
        ordemServico.incluirPecaInsumos(List.of(peca),
                List.of(new ItemQuantidade(peca.getId(), BigDecimal.valueOf(2))));
        ordemServico.atualizaStatus(StatusOS.AGUARDANDO_APROVACAO);
    }

    private static PecaInsumo criarPeca() throws ReflectiveOperationException {
        PecaInsumo peca = new PecaInsumo(TipoItem.PECA, "VELA", "Vela", null, UnidadeMedida.UN,
                BigDecimal.TEN, BigDecimal.TEN);
        var campoId = BaseEntity.class.getDeclaredField("id");
        campoId.setAccessible(true);
        campoId.set(peca, UUID.randomUUID());
        return peca;
    }

    private void verificarQueNadaMudou() {
        verify(ordemServicoRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }
}
