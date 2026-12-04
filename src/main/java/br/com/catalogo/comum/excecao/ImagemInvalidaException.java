package br.com.catalogo.comum.excecao;

public class ImagemInvalidaException extends RuntimeException {

    public ImagemInvalidaException(String mensagem) {
        super(mensagem);
    }

    public ImagemInvalidaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
