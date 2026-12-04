package br.com.catalogo.imagem;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import org.springframework.web.multipart.MultipartFile;

import br.com.catalogo.comum.excecao.ImagemInvalidaException;

/**
 * Foto enviada ja conferida (formato real) e com o nome com que sera guardada.
 * Usada pelas duas implementacoes de {@link ArmazenamentoImagem}.
 */
record ArquivoValidado(String nome, TipoImagem tipo, byte[] conteudo) {

    static ArquivoValidado de(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ImagemInvalidaException("Nenhuma foto foi enviada");
        }
        try {
            byte[] conteudo = arquivo.getBytes();
            TipoImagem tipo = TipoImagem.detectar(conteudo)
                    .orElseThrow(() -> new ImagemInvalidaException("Formato invalido. Use JPG, PNG ou WEBP"));
            // Nome aleatorio: evita colisao e nunca usa o nome enviado pelo usuario.
            return new ArquivoValidado(UUID.randomUUID() + tipo.extensao(), tipo, conteudo);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler a foto", e);
        }
    }

    ImagemArmazenada comoImagemArmazenada() {
        return new ImagemArmazenada(nome, tipo.contentType());
    }
}
