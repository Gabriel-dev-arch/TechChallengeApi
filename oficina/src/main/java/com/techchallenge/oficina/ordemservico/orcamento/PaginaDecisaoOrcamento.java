package com.techchallenge.oficina.ordemservico.orcamento;

import org.springframework.web.util.HtmlUtils;

/** Páginas simples que o cliente vê ao clicar nos links do e-mail do orçamento. */
final class PaginaDecisaoOrcamento {

    private static final String MODELO = """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>%1$s</title>
              <style>
                body { font-family: sans-serif; max-width: 480px; margin: 48px auto; padding: 0 16px; color: #222; }
                button { padding: 12px 24px; font-size: 16px; cursor: pointer; }
              </style>
            </head>
            <body>
              <h1>%1$s</h1>
              %2$s
            </body>
            </html>
            """;

    private static final String FORMULARIO = """
            <p>Sua decisão só é registrada depois que você confirmar.</p>
              <form method="post" action="decisao">
                <input type="hidden" name="token" value="%s">
                <input type="hidden" name="acao" value="%s">
                <button type="submit">Confirmar</button>
              </form>""";

    private PaginaDecisaoOrcamento() {
    }

    static String confirmacao(String token, Decisao decisao) {
        String titulo = decisao == Decisao.APROVAR ? "Aprovar o orçamento?" : "Recusar o orçamento?";
        return MODELO.formatted(titulo, FORMULARIO.formatted(HtmlUtils.htmlEscape(token, "UTF-8"), decisao.name()));
    }

    static String resultado(Decisao decisao) {
        return decisao == Decisao.APROVAR
                ? mensagem("Orçamento aprovado", "Obrigado! A oficina já pode iniciar o serviço.")
                : mensagem("Orçamento recusado", "Sua decisão foi registrada. O serviço não será executado.");
    }

    static String erro(String mensagem) {
        return mensagem("Não foi possível registrar sua decisão", mensagem);
    }

    private static String mensagem(String titulo, String texto) {
        return MODELO.formatted(titulo, "<p>" + HtmlUtils.htmlEscape(texto, "UTF-8") + "</p>");
    }
}
