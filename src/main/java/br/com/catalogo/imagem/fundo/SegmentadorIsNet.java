package br.com.catalogo.imagem.fundo;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import br.com.catalogo.config.AppProperties;

/**
 * Segmentacao com o modelo IS-Net (isnet-general-use, licenca Apache-2.0) via ONNX Runtime.
 *
 * <p>O pre e pos-processamento seguem o projeto rembg: imagem 1024x1024, valores divididos pelo
 * maior pixel e centralizados em 0.5; a saida e normalizada para 0..1 e redimensionada para a foto.
 * O modelo e carregado na primeira foto processada (leva ~2 s) e reutilizado depois.
 */
@Component
public class SegmentadorIsNet implements SegmentadorDeImagem, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(SegmentadorIsNet.class);
    private static final int LADO = 1024;

    private final Path arquivoModelo;
    private OrtEnvironment ambiente;
    private volatile OrtSession sessao;

    public SegmentadorIsNet(AppProperties properties) {
        this.arquivoModelo = Path.of(properties.remocaoFundo().modelo()).toAbsolutePath().normalize();
    }

    @Override
    public boolean disponivel() {
        return Files.isRegularFile(arquivoModelo);
    }

    @Override
    public float[][] segmentar(BufferedImage imagemRgb) {
        OrtSession modelo = sessao();
        float[] entrada = preprocessar(imagemRgb);
        try (OnnxTensor tensor = OnnxTensor.createTensor(ambiente, FloatBuffer.wrap(entrada), new long[] { 1, 3, LADO, LADO });
                OrtSession.Result resultado = modelo.run(Map.of(modelo.getInputNames().iterator().next(), tensor))) {
            float[][] predicao = ((float[][][][]) resultado.get(0).getValue())[0][0];
            normalizar(predicao);
            return redimensionar(predicao, imagemRgb.getWidth(), imagemRgb.getHeight());
        } catch (OrtException e) {
            throw new IllegalStateException("Falha ao executar o modelo de remocao de fundo", e);
        }
    }

    private OrtSession sessao() {
        OrtSession atual = sessao;
        if (atual != null) {
            return atual;
        }
        synchronized (this) {
            if (sessao == null) {
                try {
                    long inicio = System.currentTimeMillis();
                    ambiente = OrtEnvironment.getEnvironment();
                    OrtSession.SessionOptions opcoes = new OrtSession.SessionOptions();
                    opcoes.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
                    sessao = ambiente.createSession(arquivoModelo.toString(), opcoes);
                    log.info("Modelo de remocao de fundo carregado em {} ms", System.currentTimeMillis() - inicio);
                } catch (OrtException e) {
                    throw new IllegalStateException("Nao foi possivel carregar o modelo: " + arquivoModelo, e);
                }
            }
            return sessao;
        }
    }

    /** Converte a foto no tensor de entrada [1, 3, 1024, 1024] (canais separados, RGB). */
    private static float[] preprocessar(BufferedImage imagem) {
        BufferedImage reduzida = new BufferedImage(LADO, LADO, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = reduzida.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(imagem, 0, 0, LADO, LADO, null);
        g.dispose();

        int[] pixels = reduzida.getRGB(0, 0, LADO, LADO, null, 0, LADO);
        int maior = 1;
        for (int p : pixels) {
            maior = Math.max(maior, Math.max((p >> 16) & 0xFF, Math.max((p >> 8) & 0xFF, p & 0xFF)));
        }
        int area = LADO * LADO;
        float[] tensor = new float[3 * area];
        for (int i = 0; i < area; i++) {
            int p = pixels[i];
            tensor[i] = ((p >> 16) & 0xFF) / (float) maior - 0.5f;
            tensor[area + i] = ((p >> 8) & 0xFF) / (float) maior - 0.5f;
            tensor[2 * area + i] = (p & 0xFF) / (float) maior - 0.5f;
        }
        return tensor;
    }

    private static void normalizar(float[][] predicao) {
        float menor = Float.MAX_VALUE;
        float maior = -Float.MAX_VALUE;
        for (float[] linha : predicao) {
            for (float v : linha) {
                menor = Math.min(menor, v);
                maior = Math.max(maior, v);
            }
        }
        float faixa = Math.max(maior - menor, 1e-6f);
        for (float[] linha : predicao) {
            for (int x = 0; x < linha.length; x++) {
                linha[x] = (linha[x] - menor) / faixa;
            }
        }
    }

    /** Amplia a mascara 1024x1024 para o tamanho da foto, com interpolacao suave. */
    private static float[][] redimensionar(float[][] mascara, int largura, int altura) {
        BufferedImage pequena = new BufferedImage(LADO, LADO, BufferedImage.TYPE_BYTE_GRAY);
        WritableRaster raster = pequena.getRaster();
        for (int y = 0; y < LADO; y++) {
            for (int x = 0; x < LADO; x++) {
                raster.setSample(x, y, 0, Math.round(mascara[y][x] * 255));
            }
        }
        BufferedImage grande = new BufferedImage(largura, altura, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = grande.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(pequena, 0, 0, largura, altura, null);
        g.dispose();

        float[][] resultado = new float[altura][largura];
        WritableRaster saida = grande.getRaster();
        for (int y = 0; y < altura; y++) {
            for (int x = 0; x < largura; x++) {
                resultado[y][x] = saida.getSample(x, y, 0) / 255f;
            }
        }
        return resultado;
    }

    @Override
    public void destroy() throws OrtException {
        if (sessao != null) {
            sessao.close();
        }
    }
}
