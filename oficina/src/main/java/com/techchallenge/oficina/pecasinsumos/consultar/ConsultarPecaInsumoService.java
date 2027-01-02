package com.techchallenge.oficina.pecasinsumos.consultar;

import com.techchallenge.oficina.pecasinsumos.dominio.PecaInsumoNaoEncontradoException;
import com.techchallenge.oficina.pecasinsumos.dominio.PecaInsumoRepository;
import com.techchallenge.oficina.pecasinsumos.dominio.PecaInsumoResponse;
import com.techchallenge.oficina.pecasinsumos.dominio.TipoItem;
import com.techchallenge.oficina.shared.pagination.PageQuery;
import com.techchallenge.oficina.shared.pagination.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ConsultarPecaInsumoService {

    private final PecaInsumoRepository pecaInsumoRepository;

    public ConsultarPecaInsumoService(PecaInsumoRepository pecaInsumoRepository) {
        this.pecaInsumoRepository = pecaInsumoRepository;
    }

    public PecaInsumoResponse buscar(UUID id) {
        return pecaInsumoRepository.findById(id).map(PecaInsumoResponse::from)
                .orElseThrow(() -> new PecaInsumoNaoEncontradoException(id));
    }

    public PageResult<PecaInsumoResponse> listar(TipoItem tipo, String nome, PageQuery query){
        String filtroNome = "";
        if (nome != null) {
            filtroNome = nome.strip();
        }
        return pecaInsumoRepository.listarAtivos(tipo, filtroNome, query).map(PecaInsumoResponse::from);
    }
}
