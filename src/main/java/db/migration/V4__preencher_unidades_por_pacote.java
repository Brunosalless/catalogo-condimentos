package db.migration;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * Preenche "unidades_por_pacote" dos produtos ja cadastrados.
 *
 * <p>A regra esta copiada aqui de proposito (e nao importada de RegraDePacote): uma migracao
 * ja aplicada nunca deve mudar de comportamento, mesmo que a regra do sistema mude depois.
 * Feita em Java porque interpretar textos como "15g" em SQL nao e portavel entre H2 e PostgreSQL.
 */
public class V4__preencher_unidades_por_pacote extends BaseJavaMigration {

    private static final Pattern PESO = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(kg|gr|g)\\b");

    @Override
    public void migrate(Context context) throws Exception {
        Connection conexao = context.getConnection();
        try (Statement consulta = conexao.createStatement();
                ResultSet produtos = consulta.executeQuery("SELECT id, nome, unidade FROM produto");
                PreparedStatement atualizar = conexao.prepareStatement(
                        "UPDATE produto SET unidades_por_pacote = ? WHERE id = ?")) {
            while (produtos.next()) {
                atualizar.setInt(1, sugerir(produtos.getString("nome"), produtos.getString("unidade")));
                atualizar.setLong(2, produtos.getLong("id"));
                atualizar.addBatch();
            }
            atualizar.executeBatch();
        }
    }

    private static int sugerir(String nome, String unidade) {
        if (unidade == null) {
            return 1;
        }
        Matcher matcher = PESO.matcher(unidade.toLowerCase(Locale.ROOT));
        if (!matcher.find()) {
            return 1;
        }
        BigDecimal gramas = new BigDecimal(matcher.group(1).replace(',', '.'));
        if ("kg".equals(matcher.group(2))) {
            gramas = gramas.multiply(BigDecimal.valueOf(1000));
        }
        String nomeNormalizado = Normalizer.normalize(nome == null ? "" : nome, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).strip();

        int comparacao50 = gramas.compareTo(BigDecimal.valueOf(50));
        if (comparacao50 < 0) {
            return nomeNormalizado.contains("chocolate colorido") ? 10 : 12;
        }
        if (comparacao50 == 0) {
            return nomeNormalizado.startsWith("oregano") ? 1 : 10;
        }
        return gramas.compareTo(BigDecimal.valueOf(100)) == 0 ? 5 : 1;
    }
}
