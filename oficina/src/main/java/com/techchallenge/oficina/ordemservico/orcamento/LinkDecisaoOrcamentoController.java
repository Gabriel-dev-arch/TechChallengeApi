package com.techchallenge.oficina.ordemservico.orcamento;

import com.techchallenge.oficina.ordemservico.dominio.exception.TokenDecisaoInvalidoException;
import com.techchallenge.oficina.shared.excecoes.ConflitoException;
import com.techchallenge.oficina.shared.excecoes.RecursoNaoEncontradoException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

/** O GET só mostra a confirmação, porque filtros de e-mail abrem os links sozinhos. Quem decide é o POST. */
@Tag(name = "Aprovação externa do orçamento")
@RestController
@RequestMapping(path = "/public/orcamentos/decisao", produces = LinkDecisaoOrcamentoController.HTML)
public class LinkDecisaoOrcamentoController {

    static final String HTML = "text/html;charset=UTF-8";

    private final TokenDecisaoOrcamento tokenDecisaoOrcamento;
    private final DecidirOrcamentoService decidirOrcamentoService;

    public LinkDecisaoOrcamentoController(TokenDecisaoOrcamento tokenDecisaoOrcamento,
                                          DecidirOrcamentoService decidirOrcamentoService) {
        this.tokenDecisaoOrcamento = tokenDecisaoOrcamento;
        this.decidirOrcamentoService = decidirOrcamentoService;
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Abrir a confirmação do link do e-mail", description = "Mostra a página de confirmação, sem alterar a OS")
    public ResponseEntity<String> confirmar(@RequestParam(required = false) String token,
                                            @RequestParam(required = false) String acao) {
        Decisao decisao = decisaoDe(acao);
        tokenDecisaoOrcamento.validar(token);
        return pagina(HttpStatus.OK, PaginaDecisaoOrcamento.confirmacao(token, decisao));
    }

    @PostMapping
    @SecurityRequirements
    @Operation(summary = "Registrar a decisão do link do e-mail", description = "Aprova ou recusa o orçamento da OS indicada pelo token")
    public ResponseEntity<String> decidir(@RequestParam(required = false) String token,
                                          @RequestParam(required = false) String acao) {
        Decisao decisao = decisaoDe(acao);
        decidirOrcamentoService.decidir(tokenDecisaoOrcamento.validar(token), decisao);
        return pagina(HttpStatus.OK, PaginaDecisaoOrcamento.resultado(decisao));
    }

    @ExceptionHandler(TokenDecisaoInvalidoException.class)
    ResponseEntity<String> tokenInvalido(TokenDecisaoInvalidoException ex) {
        return pagina(HttpStatus.BAD_REQUEST, PaginaDecisaoOrcamento.erro(ex.getMessage() + "."));
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ResponseEntity<String> naoEncontrada() {
        return pagina(HttpStatus.NOT_FOUND, PaginaDecisaoOrcamento.erro("A ordem de serviço não foi encontrada."));
    }

    @ExceptionHandler({ConflitoException.class, ObjectOptimisticLockingFailureException.class})
    ResponseEntity<String> decisaoJaTomada() {
        return pagina(HttpStatus.CONFLICT, PaginaDecisaoOrcamento.erro("Este orçamento não está mais aguardando uma decisão."));
    }

    private static Decisao decisaoDe(String acao) {
        return Arrays.stream(Decisao.values())
                .filter(decisao -> decisao.name().equalsIgnoreCase(acao))
                .findFirst()
                .orElseThrow(() -> new TokenDecisaoInvalidoException("O link de aprovação é inválido"));
    }

    private static ResponseEntity<String> pagina(HttpStatus status, String html) {
        return ResponseEntity.status(status)
                .header("Content-Type", HTML)
                .header("Referrer-Policy", "no-referrer") // o token está na URL
                .body(html);
    }
}
