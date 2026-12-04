package br.com.catalogo.imagem;

import java.util.Arrays;
import java.util.Optional;

/**
 * Formatos de foto aceitos. O tipo e detectado pelos primeiros bytes do arquivo
 * (assinatura), e nao pelo nome ou Content-Type enviados pelo cliente.
 */
public enum TipoImagem {

    JPEG(".jpg", "image/jpeg") {
        @Override
        boolean corresponde(byte[] b) {
            return comecaCom(b, 0xFF, 0xD8, 0xFF);
        }
    },
    PNG(".png", "image/png") {
        @Override
        boolean corresponde(byte[] b) {
            return comecaCom(b, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
        }
    },
    WEBP(".webp", "image/webp") {
        @Override
        boolean corresponde(byte[] b) {
            return comecaCom(b, 'R', 'I', 'F', 'F')
                    && b.length >= 12 && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
        }
    };

    private final String extensao;
    private final String contentType;

    TipoImagem(String extensao, String contentType) {
        this.extensao = extensao;
        this.contentType = contentType;
    }

    abstract boolean corresponde(byte[] bytes);

    public static Optional<TipoImagem> detectar(byte[] bytes) {
        return Arrays.stream(values()).filter(tipo -> tipo.corresponde(bytes)).findFirst();
    }

    public String extensao() {
        return extensao;
    }

    public String contentType() {
        return contentType;
    }

    private static boolean comecaCom(byte[] bytes, int... assinatura) {
        if (bytes.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if ((bytes[i] & 0xFF) != assinatura[i]) {
                return false;
            }
        }
        return true;
    }
}
