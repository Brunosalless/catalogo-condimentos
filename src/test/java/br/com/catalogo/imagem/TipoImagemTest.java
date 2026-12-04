package br.com.catalogo.imagem;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class TipoImagemTest {

    @Test
    void detectaJpeg() {
        assertThat(TipoImagem.detectar(new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00 }))
                .contains(TipoImagem.JPEG);
    }

    @Test
    void detectaPng() {
        byte[] png = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00 };
        assertThat(TipoImagem.detectar(png)).contains(TipoImagem.PNG);
    }

    @Test
    void detectaWebp() {
        byte[] webp = "RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);
        assertThat(TipoImagem.detectar(webp)).contains(TipoImagem.WEBP);
    }

    @Test
    void rejeitaArquivoQueNaoEImagem() {
        assertThat(TipoImagem.detectar("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(TipoImagem.detectar(new byte[0])).isEmpty();
    }
}
