package br.com.catalogo.comum.excecao;

/**
 * Operacao valida no formato, mas que viola uma regra do negocio (ex.: limite de fotos).
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
