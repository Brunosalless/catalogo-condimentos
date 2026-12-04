package br.com.catalogo.produto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RegraDePacoteTest {

    @ParameterizedTest(name = "{0} {1} -> {2}")
    @CsvSource({
            // abaixo de 50g: 12 unidades
            "Alho frito,              15g,       12",
            "Salsa,                   5g,        12",
            "Canela em pó,            10gr,      12",
            "Chocolate colorido,      20g,       10",
            "Chocolate Colorido,      Pote 30g,  10",
            // 50g: 10 unidades, exceto oregano
            "Chimichurri,             50g,       10",
            "Orégano,                 50g,       1",
            "OREGANO,                 50GR,      1",
            "Orégano,                 30g,       12",
            // 100g: 5 unidades
            "Açafrão,                 100g,      5",
            "Pimenta do reino,        100 g,     5",
            // demais tamanhos e formatos: por unidade
            "Alho frito,              60g,       1",
            "Alho,                    150g,      1",
            "Sal grosso branco,       500g,      1",
            "Sal grosso branco,       1kg,       1",
            "Molho shoyu,             150ml,     1",
            "Noz-moscada,             1 unidade, 1",
            "Canela em casca,         12,        1",
    })
    void sugereUnidadesPorPacotePelaEmbalagem(String nome, String unidade, int esperado) {
        assertThat(RegraDePacote.sugerirUnidadesPorPacote(nome, unidade)).isEqualTo(esperado);
    }

    @ParameterizedTest
    @CsvSource(value = { "NULL", "''", "sem peso" }, nullValues = "NULL")
    void embalagemSemPesoEVendidaPorUnidade(String unidade) {
        assertThat(RegraDePacote.sugerirUnidadesPorPacote("Qualquer", unidade)).isEqualTo(RegraDePacote.UNIDADE);
    }
}
