package com.techchallenge.oficina.ordemservico.cadastrar;

import com.techchallenge.oficina.autenticacao.dominio.ControleDeAcesso;
import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.exception.OrdemServicoNaoEncontradaException;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.orcamento.DecidirOrcamentoService;
import com.techchallenge.oficina.ordemservico.orcamento.Decisao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Rotas do cliente: o CLIENTE só aprova ou recusa OS do próprio documento. */
@Service
public class ClienteAprovaRecusaOSService {

    private final OrdemServicoRepository repository;
    private final ControleDeAcesso controleDeAcesso;
    private final DecidirOrcamentoService decidirOrcamentoService;

    public ClienteAprovaRecusaOSService(OrdemServicoRepository repository,
                                        ControleDeAcesso controleDeAcesso,
                                        DecidirOrcamentoService decidirOrcamentoService) {
        this.repository = repository;
        this.controleDeAcesso = controleDeAcesso;
        this.decidirOrcamentoService = decidirOrcamentoService;
    }

    @Transactional
    public void aprovaOS(UUID id) {
        verificaDonoDaOs(id);
        decidirOrcamentoService.decidir(id, Decisao.APROVAR);
    }

    /** Recusa o orçamento e devolve ao estoque as peças reservadas para a OS. */
    @Transactional
    public void recusaOS(UUID id) {
        verificaDonoDaOs(id);
        decidirOrcamentoService.decidir(id, Decisao.RECUSAR);
    }

    private void verificaDonoDaOs(UUID id) {
        OrdemServico os = repository.findById(id).orElseThrow(() -> new OrdemServicoNaoEncontradaException(id));
        controleDeAcesso.verificarDono(os.getCliente().getDocumento());
    }
}
