package br.com.catalogo.nuvem;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Provedores como Neon e Render informam o banco como "postgresql://usuario:senha@host/banco".
 * O Java (JDBC) precisa de "jdbc:postgresql://host/banco", com usuario e senha separados.
 */
public final class EnderecoDoBanco {

    private EnderecoDoBanco() {
    }

    /** @return propriedades do Spring a definir, ou vazio se o endereco ja estiver no formato JDBC */
    public static Map<String, String> converter(String endereco) {
        Map<String, String> propriedades = new LinkedHashMap<>();
        if (endereco == null || !(endereco.startsWith("postgres://") || endereco.startsWith("postgresql://"))) {
            return propriedades;
        }
        URI uri = URI.create(endereco.strip());
        String porta = uri.getPort() == -1 ? "" : ":" + uri.getPort();
        // channel_binding e uma opcao do cliente "psql" que o driver Java nao usa neste formato.
        String opcoes = uri.getRawQuery() == null ? ""
                : uri.getRawQuery().replaceAll("(^|&)channel_binding=[^&]*", "").replaceFirst("^&", "");
        propriedades.put("spring.datasource.url",
                "jdbc:postgresql://" + uri.getHost() + porta + uri.getRawPath() + (opcoes.isEmpty() ? "" : "?" + opcoes));

        if (uri.getRawUserInfo() != null) {
            String[] partes = uri.getRawUserInfo().split(":", 2);
            propriedades.put("spring.datasource.username", decodificar(partes[0]));
            propriedades.put("spring.datasource.password", partes.length > 1 ? decodificar(partes[1]) : "");
        }
        return propriedades;
    }

    private static String decodificar(String texto) {
        return URLDecoder.decode(texto.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
