package br.com.catalogo.produto;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Regra comercial de quantas unidades vem em cada pacote, a partir do peso da embalagem:
 * <ul>
 * <li>abaixo de 50g: 12 unidades (chocolate colorido: 10);</li>
 * <li>50g: 10 unidades (oregano 50g: vendido por unidade);</li>
 * <li>100g: 5 unidades;</li>
 * <li>demais tamanhos: vendido por unidade.</li>
 * </ul>
 * E so uma sugestao: cada produto pode ter o valor ajustado no painel.
 */
public final class RegraDePacote {

    public static final int UNIDADE = 1;

    private static final Pattern PESO = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(kg|gr|g)\\b");

    private RegraDePacote() {
    }

    public static int sugerirUnidadesPorPacote(String nome, String unidade) {
        Optional<BigDecimal> gramas = pesoEmGramas(unidade);
        if (gramas.isEmpty()) {
            return UNIDADE;
        }
        String nomeNormalizado = normalizar(nome);
        int comparacao50 = gramas.get().compareTo(BigDecimal.valueOf(50));

        if (comparacao50 < 0) {
            return nomeNormalizado.contains("chocolate colorido") ? 10 : 12;
        }
        if (comparacao50 == 0) {
            return nomeNormalizado.startsWith("oregano") ? UNIDADE : 10;
        }
        if (gramas.get().compareTo(BigDecimal.valueOf(100)) == 0) {
            return 5;
        }
        return UNIDADE;
    }

    /** Le o peso de textos como "15g", "15gr", "Pote 100g" ou "1kg". */
    static Optional<BigDecimal> pesoEmGramas(String unidade) {
        if (unidade == null) {
            return Optional.empty();
        }
        Matcher matcher = PESO.matcher(unidade.toLowerCase(Locale.ROOT));
        if (!matcher.find()) {
            return Optional.empty();
        }
        BigDecimal valor = new BigDecimal(matcher.group(1).replace(',', '.'));
        return Optional.of("kg".equals(matcher.group(2)) ? valor.multiply(BigDecimal.valueOf(1000)) : valor);
    }

    private static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).strip();
    }
}
