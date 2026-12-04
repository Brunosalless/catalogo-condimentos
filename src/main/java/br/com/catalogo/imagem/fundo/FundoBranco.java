package br.com.catalogo.imagem.fundo;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Optional;

/**
 * Coloca o produto sobre fundo branco, a partir da mascara do segmentador, e o centraliza
 * numa imagem quadrada com margem (padrao das fotos do catalogo).
 *
 * <p>Para nao "comer" partes do produto, a mascara e reforcada: o interior fica 100% opaco,
 * a borda e expandida em alguns pixels e so valores muito baixos viram fundo.
 */
final class FundoBranco {

    /** Mascara acima disto ja conta como 100% produto (interior solido). */
    private static final float OPACO_A_PARTIR_DE = 0.85f;
    /** Mascara abaixo disto e considerada fundo puro (remove ruido). */
    private static final float FUNDO_ABAIXO_DE = 0.04f;
    /** Limite para considerar o pixel parte do produto ao calcular o recorte. */
    private static final float LIMITE_RECORTE = 0.5f;
    /** Area minima do produto (fracao da foto) para confiar no resultado. */
    private static final double AREA_MINIMA = 0.005;

    private FundoBranco() {
    }

    /**
     * @return a foto com fundo branco, ou vazio se nenhum produto foi identificado
     *         (nesse caso e melhor usar a foto original do que entregar uma imagem em branco)
     */
    static Optional<BufferedImage> aplicar(BufferedImage rgb, float[][] mascara, double margem) {
        int largura = rgb.getWidth();
        int altura = rgb.getHeight();
        float[][] alfa = expandir(reforcar(mascara), raioDeExpansao(largura, altura));

        int minX = largura, minY = altura, maxX = -1, maxY = -1;
        long pixelsDoProduto = 0;
        BufferedImage composta = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < altura; y++) {
            for (int x = 0; x < largura; x++) {
                float a = alfa[y][x];
                int p = rgb.getRGB(x, y);
                int r = misturar((p >> 16) & 0xFF, a);
                int g = misturar((p >> 8) & 0xFF, a);
                int b = misturar(p & 0xFF, a);
                composta.setRGB(x, y, (r << 16) | (g << 8) | b);
                if (a >= LIMITE_RECORTE) {
                    pixelsDoProduto++;
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (pixelsDoProduto < (long) largura * altura * AREA_MINIMA) {
            return Optional.empty();
        }
        return Optional.of(centralizarEmQuadrado(composta, minX, minY, maxX, maxY, margem));
    }

    private static float[][] reforcar(float[][] mascara) {
        float[][] alfa = new float[mascara.length][];
        for (int y = 0; y < mascara.length; y++) {
            alfa[y] = new float[mascara[y].length];
            for (int x = 0; x < mascara[y].length; x++) {
                float m = mascara[y][x];
                alfa[y][x] = m < FUNDO_ABAIXO_DE ? 0f : Math.min(1f, m / OPACO_A_PARTIR_DE);
            }
        }
        return alfa;
    }

    /** ~0,2% do maior lado (3 px numa foto de 1600 px): cobre pequenas falhas na borda do produto. */
    private static int raioDeExpansao(int largura, int altura) {
        return Math.max(1, Math.round(Math.max(largura, altura) * 0.002f));
    }

    /** Dilatacao (filtro de maximo) separavel: horizontal e depois vertical. */
    private static float[][] expandir(float[][] alfa, int raio) {
        int altura = alfa.length;
        int largura = alfa[0].length;
        float[][] horizontal = new float[altura][largura];
        for (int y = 0; y < altura; y++) {
            for (int x = 0; x < largura; x++) {
                float maximo = 0f;
                for (int dx = Math.max(0, x - raio); dx <= Math.min(largura - 1, x + raio); dx++) {
                    maximo = Math.max(maximo, alfa[y][dx]);
                }
                horizontal[y][x] = maximo;
            }
        }
        float[][] resultado = new float[altura][largura];
        for (int y = 0; y < altura; y++) {
            for (int x = 0; x < largura; x++) {
                float maximo = 0f;
                for (int dy = Math.max(0, y - raio); dy <= Math.min(altura - 1, y + raio); dy++) {
                    maximo = Math.max(maximo, horizontal[dy][x]);
                }
                resultado[y][x] = maximo;
            }
        }
        return resultado;
    }

    /** Mistura a cor do pixel com branco conforme a opacidade (0 = branco, 1 = cor original). */
    private static int misturar(int cor, float alfa) {
        return Math.round(cor * alfa + 255 * (1 - alfa));
    }

    private static BufferedImage centralizarEmQuadrado(BufferedImage imagem, int minX, int minY, int maxX, int maxY,
            double margem) {
        int larguraProduto = maxX - minX + 1;
        int alturaProduto = maxY - minY + 1;
        int lado = (int) Math.ceil(Math.max(larguraProduto, alturaProduto) * (1 + 2 * margem));

        BufferedImage quadrado = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = quadrado.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, lado, lado);
        int destinoX = (lado - larguraProduto) / 2;
        int destinoY = (lado - alturaProduto) / 2;
        g.drawImage(imagem, destinoX, destinoY, destinoX + larguraProduto, destinoY + alturaProduto,
                minX, minY, maxX + 1, maxY + 1, null);
        g.dispose();
        return quadrado;
    }
}
