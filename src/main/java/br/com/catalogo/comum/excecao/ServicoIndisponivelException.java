package br.com.catalogo.comum.excecao;

/**
 * Recurso opcional do sistema que nao esta disponivel neste servidor (HTTP 503).
 */
public class ServicoIndisponivelException extends RuntimeException {

    public ServicoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
