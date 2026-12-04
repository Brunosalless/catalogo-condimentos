package br.com.catalogo.imagem.fundo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

import br.com.catalogo.config.AppProperties;

/**
 * Executa o modelo de IA de verdade. E pulado automaticamente quando o modelo nao esta baixado
 * (ex.: numa maquina nova), para nao quebrar o build.
 */
class SegmentadorIsNetTest {

    @Test
    void separaUmObjetoCentralDoFundo() throws Exception {
        AppProperties properties = new AppProperties(null, null, null,
                new AppProperties.RemocaoFundo("./modelos/isnet-general-use.onnx", 1600, 0.06));
        SegmentadorIsNet segmentador = new SegmentadorIsNet(properties);
        assumeTrue(segmentador.disponivel(), "Modelo nao instalado: teste ignorado");

        // "Pote" vermelho com tampa amarela, no centro de um fundo de mesa marrom.
        BufferedImage foto = new BufferedImage(600, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = foto.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(150, 110, 70));
        g.fillRect(0, 0, 600, 600);
        g.setColor(new Color(200, 30, 20));
        g.fillRoundRect(200, 180, 200, 300, 40, 40);
        g.setColor(new Color(250, 200, 30));
        g.fillRect(210, 140, 180, 50);
        g.dispose();

        try {
            float[][] mascara = segmentador.segmentar(foto);
            assertThat(mascara).hasNumberOfRows(600);
            assertThat(mascara[0]).hasSize(600);
            assertThat(mascara[330][300]).as("centro do pote").isGreaterThan(0.5f);
            assertThat(mascara[20][20]).as("canto do fundo").isLessThan(0.5f);
            assertThat(mascara[580][580]).as("canto do fundo").isLessThan(0.5f);
        } finally {
            segmentador.destroy();
        }
    }
}
