package br.com.catalogo.imagem.fundo;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class FundoBrancoTest {

    private static final int VERMELHO = new Color(200, 30, 20).getRGB() & 0xFFFFFF;
    private static final int BRANCO = 0xFFFFFF;

    /** Foto 200x100: fundo cinza com um "produto" vermelho de 40x60 na posicao (20, 20). */
    private static BufferedImage fotoComProduto() {
        BufferedImage foto = new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = foto.createGraphics();
        g.setColor(Color.GRAY);
        g.fillRect(0, 0, 200, 100);
        g.setColor(new Color(VERMELHO));
        g.fillRect(20, 20, 40, 60);
        g.dispose();
        return foto;
    }

    /** Mascara "perfeita" do produto, com valor de confianca configuravel no interior. */
    private static float[][] mascaraDoProduto(float confianca) {
        float[][] mascara = new float[100][200];
        for (int y = 20; y < 80; y++) {
            for (int x = 20; x < 60; x++) {
                mascara[y][x] = confianca;
            }
        }
        return mascara;
    }

    @Test
    void trocaOFundoPorBrancoEPreservaOProduto() {
        BufferedImage resultado = FundoBranco.aplicar(fotoComProduto(), mascaraDoProduto(1f), 0.10).orElseThrow();

        // Imagem quadrada: maior lado do produto (~60, +1 px da expansao de borda) + 10% de margem de cada lado.
        assertThat(resultado.getWidth()).isEqualTo(resultado.getHeight()).isBetween(72, 76);
        int centro = resultado.getWidth() / 2;
        assertThat(resultado.getRGB(centro, centro) & 0xFFFFFF).isEqualTo(VERMELHO);
        assertThat(resultado.getRGB(1, 1) & 0xFFFFFF).isEqualTo(BRANCO);
        assertThat(resultado.getRGB(resultado.getWidth() - 2, resultado.getHeight() - 2) & 0xFFFFFF).isEqualTo(BRANCO);
    }

    @Test
    void interiorComConfiancaMediaContinuaSolido() {
        // O modelo as vezes da 0.9 dentro do produto; nao pode ficar "desbotado".
        BufferedImage resultado = FundoBranco.aplicar(fotoComProduto(), mascaraDoProduto(0.9f), 0.06).orElseThrow();
        int centro = resultado.getWidth() / 2;
        assertThat(resultado.getRGB(centro, centro) & 0xFFFFFF).isEqualTo(VERMELHO);
    }

    @Test
    void naoCortaABordaDoProduto() {
        // Mascara 1px menor que o produto (falha comum na borda): a expansao deve recuperar a borda.
        float[][] mascara = new float[100][200];
        for (int y = 21; y < 79; y++) {
            for (int x = 21; x < 59; x++) {
                mascara[y][x] = 1f;
            }
        }
        BufferedImage resultado = FundoBranco.aplicar(fotoComProduto(), mascara, 0.0).orElseThrow();

        // Na linha do meio, o produto inteiro (40 px de largura) deve continuar vermelho.
        int meio = resultado.getHeight() / 2;
        int pixelsVermelhos = 0;
        for (int x = 0; x < resultado.getWidth(); x++) {
            if ((resultado.getRGB(x, meio) & 0xFFFFFF) == VERMELHO) {
                pixelsVermelhos++;
            }
        }
        assertThat(pixelsVermelhos).as("largura do produto preservada, sem perder a borda").isEqualTo(40);
    }

    @Test
    void semProdutoIdentificadoNaoDevolveImagemEmBranco() {
        Optional<BufferedImage> resultado = FundoBranco.aplicar(fotoComProduto(), new float[100][200], 0.06);
        assertThat(resultado).isEmpty();
    }
}
