package com.techchallenge.oficina.ordemservico.cadastrar;

import com.techchallenge.oficina.autenticacao.dominio.ControleDeAcesso;
import com.techchallenge.oficina.clientes.entidades.Cliente;
import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.exception.OrdemServicoNaoEncontradaException;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.ordemservico.orcamento.Decisao;
import com.techchallenge.oficina.ordemservico.orcamento.DecidirOrcamentoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteAprovaRecusaOSServiceTest {

    private static final String DOCUMENTO = "52998224725";

    @Mock
    private OrdemServicoRepository repository;

    @Mock
    private ControleDeAcesso controleDeAcesso;

    @Mock
    private DecidirOrcamentoService decidirOrcamentoService;

    @InjectMocks
    private ClienteAprovaRecusaOSService service;

    private final UUID id = UUID.randomUUID();

    @Test
    @DisplayName("Aprovar confere o dono da OS e depois repassa a decisão")
    void deveAprovarOSDoProprioCliente() {
        dadaUmaOSDoCliente();

        service.aprovaOS(id);

        InOrder ordem = inOrder(controleDeAcesso, decidirOrcamentoService);
        ordem.verify(controleDeAcesso).verificarDono(DOCUMENTO);
        ordem.verify(decidirOrcamentoService).decidir(id, Decisao.APROVAR);
    }

    @Test
    @DisplayName("Recusar confere o dono da OS e depois repassa a decisão")
    void deveRecusarOSDoProprioCliente() {
        dadaUmaOSDoCliente();

        service.recusaOS(id);

        InOrder ordem = inOrder(controleDeAcesso, decidirOrcamentoService);
        ordem.verify(controleDeAcesso).verificarDono(DOCUMENTO);
        ordem.verify(decidirOrcamentoService).decidir(id, Decisao.RECUSAR);
    }

    @Test
    @DisplayName("Não decide o orçamento de uma OS de outro cliente")
    void naoDeveDecidirOSDeOutroCliente() {
        dadaUmaOSDoCliente();
        doThrow(new AccessDeniedException("Acesso negado")).when(controleDeAcesso).verificarDono(DOCUMENTO);

        assertThatThrownBy(() -> service.aprovaOS(id)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.recusaOS(id)).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(decidirOrcamentoService);
    }

    @Test
    @DisplayName("OS inexistente gera erro de não encontrada")
    void deveFalharParaOSInexistente() {
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.aprovaOS(id)).isInstanceOf(OrdemServicoNaoEncontradaException.class);
        assertThatThrownBy(() -> service.recusaOS(id)).isInstanceOf(OrdemServicoNaoEncontradaException.class);

        verifyNoInteractions(controleDeAcesso, decidirOrcamentoService);
    }

    private void dadaUmaOSDoCliente() {
        Cliente cliente = new Cliente("Maria", "Silva", "maria@email.com", DOCUMENTO, null);
        OrdemServico ordemServico = new OrdemServico(StatusOS.AGUARDANDO_APROVACAO, null, cliente, null);
        when(repository.findById(id)).thenReturn(Optional.of(ordemServico));
    }
}
