package br.com.catalogo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuracoes da aplicacao lidas do application.properties (prefixo "app").
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue Storage storage,
        @DefaultValue Admin admin,
        @DefaultValue Loja loja,
        @DefaultValue RemocaoFundo remocaoFundo) {

    /**
     * Remocao automatica do fundo das fotos de produto.
     *
     * @param modelo         arquivo do modelo de IA (ONNX) que separa o produto do fundo
     * @param tamanhoMaximo  maior lado, em pixels, da foto final (fotos maiores sao reduzidas)
     * @param margem         espaco em branco ao redor do produto, em fracao do tamanho (0.06 = 6%)
     */
    public record RemocaoFundo(
            @DefaultValue("./modelos/isnet-general-use.onnx") String modelo,
            @DefaultValue("1600") int tamanhoMaximo,
            @DefaultValue("0.06") double margem) {
    }

    /** Onde as fotos dos produtos sao gravadas. */
    public record Storage(@DefaultValue("./uploads") String diretorio) {
    }

    /**
     * Acesso ao painel administrativo.
     *
     * @param senha   senha de login do painel. Vazia = painel desativado (ninguem consegue entrar)
     * @param caminho endereco do painel, ex.: "/painel-k3x9q2m7wd". Use algo dificil de adivinhar
     */
    public record Admin(@DefaultValue("") String senha, @DefaultValue("/admin") String caminho) {

        private static final java.util.regex.Pattern CAMINHO_VALIDO = java.util.regex.Pattern.compile("/[a-z0-9-]{3,60}");

        public Admin {
            if (!CAMINHO_VALIDO.matcher(caminho).matches()) {
                throw new IllegalArgumentException(
                        "ADMIN_CAMINHO invalido: use '/' seguido de 3 a 60 letras minusculas, numeros ou '-' (ex.: /painel-k3x9q2)");
            }
        }

        public boolean senhaConfigurada() {
            return senha != null && !senha.isBlank();
        }
    }

    /**
     * @param whatsapp numero do vendedor que recebe os pedidos, com DDI e DDD (ex.: 5519999999999)
     */
    public record Loja(@DefaultValue("Produtos Salles") String nome, @DefaultValue("") String whatsapp) {

        /** Apenas os digitos do numero, no formato aceito pelo link wa.me. */
        public String whatsappDigitos() {
            return whatsapp == null ? "" : whatsapp.replaceAll("\\D", "");
        }
    }
}
