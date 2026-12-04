package br.com.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import br.com.catalogo.nuvem.EnderecoDoBanco;

class EnderecoDoBancoTest {

    @Test
    void converteOEnderecoDoNeonParaJdbc() {
        var propriedades = EnderecoDoBanco.converter(
                "postgresql://dono:se%40nha+1@ep-exemplo.aws.neon.tech/catalogo?sslmode=require&channel_binding=require");

        assertThat(propriedades)
                .containsEntry("spring.datasource.url",
                        "jdbc:postgresql://ep-exemplo.aws.neon.tech/catalogo?sslmode=require")
                .containsEntry("spring.datasource.username", "dono")
                .containsEntry("spring.datasource.password", "se@nha+1");
    }

    @Test
    void naoMexeEmEnderecoQueJaEJdbc() {
        assertThat(EnderecoDoBanco.converter("jdbc:postgresql://db:5432/catalogo")).isEmpty();
        assertThat(EnderecoDoBanco.converter(null)).isEmpty();
    }
}
