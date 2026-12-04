package br.com.catalogo.imagem.fundo;

import java.awt.image.BufferedImage;

/**
 * Separa o objeto principal da foto (o produto) do fundo.
 * A implementacao atual usa um modelo de IA ({@link SegmentadorIsNet}); nos testes e trocada por uma falsa.
 */
public interface SegmentadorDeImagem {

    /** Indica se o modelo esta instalado e pode ser usado. */
    boolean disponivel();

    /**
     * Calcula a mascara do objeto principal.
     *
     * @param imagemRgb foto em RGB
     * @return matriz [altura][largura] do mesmo tamanho da foto, com valores de 0 (fundo) a 1 (produto)
     */
    float[][] segmentar(BufferedImage imagemRgb);
}
