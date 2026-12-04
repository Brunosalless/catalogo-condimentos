package br.com.catalogo.imagem.fundo;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import br.com.catalogo.comum.excecao.ImagemInvalidaException;
import br.com.catalogo.comum.excecao.RegraNegocioException;
import br.com.catalogo.comum.excecao.ServicoIndisponivelException;
import br.com.catalogo.config.AppProperties;
import br.com.catalogo.imagem.TipoImagem;

/**
 * Remove o fundo de uma foto de produto e devolve um JPG com o produto centralizado sobre fundo branco.
 */
@Service
public class RemocaoDeFundoService {

    private static final Logger log = LoggerFactory.getLogger(RemocaoDeFundoService.class);
    private static final float QUALIDADE_JPEG = 0.92f;

    private final SegmentadorDeImagem segmentador;
    private final AppProperties.RemocaoFundo config;

    public RemocaoDeFundoService(SegmentadorDeImagem segmentador, AppProperties properties) {
        this.segmentador = segmentador;
        this.config = properties.remocaoFundo();
    }

    public byte[] removerFundo(MultipartFile arquivo) {
        if (!segmentador.disponivel()) {
            throw new ServicoIndisponivelException(
                    "A remocao de fundo nao esta instalada neste servidor (modelo de IA ausente)");
        }
        BufferedImage original = ler(arquivo);
        BufferedImage rgb = reduzirParaRgb(original, config.tamanhoMaximo());

        long inicio = System.currentTimeMillis();
        float[][] mascara = segmentador.segmentar(rgb);
        BufferedImage resultado = FundoBranco.aplicar(rgb, mascara, config.margem())
                .orElseThrow(() -> new RegraNegocioException(
                        "Nao foi possivel identificar o produto na foto. Use a foto original ou tire outra com o produto em destaque."));
        log.info("Fundo removido em {} ms ({}x{})", System.currentTimeMillis() - inicio, rgb.getWidth(), rgb.getHeight());
        return paraJpeg(resultado);
    }

    private static BufferedImage ler(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ImagemInvalidaException("Nenhuma foto foi enviada");
        }
        try {
            byte[] conteudo = arquivo.getBytes();
            if (TipoImagem.detectar(conteudo).isEmpty()) {
                throw new ImagemInvalidaException("Formato invalido. Use JPG, PNG ou WEBP");
            }
            BufferedImage imagem = ImageIO.read(new ByteArrayInputStream(conteudo));
            if (imagem == null) {
                throw new ImagemInvalidaException("Nao foi possivel ler a foto");
            }
            return imagem;
        } catch (IOException e) {
            throw new ImagemInvalidaException("Nao foi possivel ler a foto", e);
        }
    }

    /** Limita o tamanho (processamento mais rapido) e achata transparencias sobre branco. */
    static BufferedImage reduzirParaRgb(BufferedImage imagem, int tamanhoMaximo) {
        double escala = Math.min(1.0, (double) tamanhoMaximo / Math.max(imagem.getWidth(), imagem.getHeight()));
        int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));

        BufferedImage rgb = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, largura, altura);
        g.drawImage(imagem, 0, 0, largura, altura, null);
        g.dispose();
        return rgb;
    }

    private static byte[] paraJpeg(BufferedImage imagem) {
        ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam parametros = escritor.getDefaultWriteParam();
        parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        parametros.setCompressionQuality(QUALIDADE_JPEG);
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        try (ImageOutputStream fluxo = ImageIO.createImageOutputStream(saida)) {
            escritor.setOutput(fluxo);
            escritor.write(null, new IIOImage(imagem, null, null), parametros);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar a foto final", e);
        } finally {
            escritor.dispose();
        }
        return saida.toByteArray();
    }
}
