package com.techchallenge.oficina.ordemservico.consultar;

import com.techchallenge.oficina.autenticacao.dominio.ControleDeAcesso;
import com.techchallenge.oficina.ordemservico.dominio.OrdemServicoRepository;
import com.techchallenge.oficina.ordemservico.dominio.exception.OrdemServicoNaoEncontradaException;
import com.techchallenge.oficina.ordemservico.dominio.response.OrdemServicoResponse;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ConsultarOSService {

	private final OrdemServicoRepository repository;
	private final ControleDeAcesso controleDeAcesso;

	public ConsultarOSService(OrdemServicoRepository repository, ControleDeAcesso controleDeAcesso) {
		this.repository = repository;
		this.controleDeAcesso = controleDeAcesso;
    }

	/** Rota do cliente: o CLIENTE só consulta OS do próprio documento. */
	public OrdemServicoResponse consultarStatusOS(UUID id) {
		OrdemServico os = repository.findById(id)
				.orElseThrow(() -> new OrdemServicoNaoEncontradaException(id));
		controleDeAcesso.verificarDono(os.getCliente().getDocumento());
		return OrdemServicoResponse.from(os, os.getStatus());
	}

	public PageResult<OrdemServicoResponse> listarOrdemServicoEmAberto(StatusOS statusOs, PageQuery query) {
		List<OrdemServicoResponse> encontrado = repository.buscarPorStatus(statusOs, query)
				.stream()
				.map(OrdemServicoResponse::from).toList();
		return new PageResult<>(encontrado, query.page(), query.size(), encontrado.size());
	}

	public OrdemServicoResponse buscarOSPeloID(UUID id) {

		return repository.findById(id).stream().findFirst().map(OrdemServicoResponse::from)
				.orElseThrow(() -> new OrdemServicoNaoEncontradaException(id));
	}
}
