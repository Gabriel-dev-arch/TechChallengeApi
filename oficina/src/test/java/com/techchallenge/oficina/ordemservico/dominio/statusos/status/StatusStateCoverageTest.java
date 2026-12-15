package com.techchallenge.oficina.ordemservico.dominio.statusos.status;

import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StatusStateCoverageTest {

    private OrdemServicoRepository repository;
    private ApplicationEventPublisher eventPublisher;

    @BeforeEach
    void setUp() {
        repository = mock(OrdemServicoRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        when(repository.save(any(OrdemServico.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.saveAndFlush(any(OrdemServico.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void executarServicoFinalizaOS() {
        OrdemServico os = criarOS(StatusOS.EM_EXECUCAO);

        new ExecutarServico(repository, eventPublisher).aplicar(os);

        assertTransicao(os, StatusOS.FINALIZADA, true);
    }

    @Test
    void executarServicoRejeitaStatusInvalido() {
        assertThatThrownBy(() -> new ExecutarServico(repository, eventPublisher).aplicar(criarOS(StatusOS.RECEBIDA)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Status inválido");
    }

    @Test
    void finalizarEntregaOS() {
        OrdemServico os = criarOS(StatusOS.FINALIZADA);

        new Finalizar(repository, eventPublisher).aplicar(os);

        assertTransicao(os, StatusOS.ENTREGUE, true);
    }

    @Test
    void finalizarRejeitaStatusInvalido() {
        assertThatThrownBy(() -> new Finalizar(repository, eventPublisher).aplicar(criarOS(StatusOS.RECEBIDA)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Status inválido");
    }

    @Test
    void aguardandoAprovacaoAtualizaOS() {
        OrdemServico os = criarOS(StatusOS.EM_DIAGNOSTICO);

        new AguardandoAprovacao(repository, eventPublisher).aplicar(os);

        assertTransicao(os, StatusOS.AGUARDANDO_APROVACAO, true);
    }

    @Test
    void aguardandoAprovacaoRejeitaStatusInvalido() {
        assertThatThrownBy(() -> new AguardandoAprovacao(repository, eventPublisher).aplicar(criarOS(StatusOS.RECEBIDA)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Status inválido");
    }

    @ParameterizedTest
    @EnumSource(value = StatusOS.class, names = {"RECEBIDA", "APROVADA", "NEGADA"})
    void aprovarOuNegarRejeitaStatusSemAprovacaoPendente(StatusOS status) {
        assertThatThrownBy(() -> new AprovarOuNegar(repository, eventPublisher).aplicar(criarOS(status)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Aguardando aprovação");
    }

    @Test
    void entregarVeiculoMantemOSEntregue() {
        OrdemServico os = criarOS(StatusOS.ENTREGUE);

        new EntregarVeiculo(repository, eventPublisher).aplicar(os);

        assertTransicao(os, StatusOS.ENTREGUE, false);
    }

    @Test
    void entregarVeiculoRejeitaStatusInvalido() {
        assertThatThrownBy(() -> new EntregarVeiculo(repository, eventPublisher).aplicar(criarOS(StatusOS.FINALIZADA)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Status inválido");
    }

    private OrdemServico criarOS(StatusOS status) {
        return new OrdemServico(status, BigDecimal.ZERO,
                List.of(), List.of(), List.of(), "Diagnóstico", null, null, null);
    }

    private void assertTransicao(OrdemServico os, StatusOS statusEsperado, boolean usaSaveAndFlush) {
        assertThat(os.getStatus()).isEqualTo(statusEsperado);
        verify(eventPublisher).publishEvent(any(StatusOSAlteradoEvent.class));
        if (usaSaveAndFlush) {
            verify(repository).saveAndFlush(os);
        } else {
            verify(repository).save(os);
        }
    }
}
