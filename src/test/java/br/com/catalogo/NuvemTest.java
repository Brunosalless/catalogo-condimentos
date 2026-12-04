package br.com.catalogo;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

/** Modo nuvem: fotos guardadas no banco e acesso somente atraves do proxy. */
@SpringBootTest(properties = {
        "app.storage.tipo=banco",
        "app.proxy.segredo=segredo-do-proxy",
        "spring.datasource.url=jdbc:h2:mem:nuvem;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1" })
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NuvemTest {

    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3 };

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void semOSegredoDoProxyNadaResponde() throws Exception {
        mvc.perform(get("/api/produtos")).andExpect(status().isNotFound());
        mvc.perform(get("/api/produtos").header("X-Proxy-Secret", "errado")).andExpect(status().isNotFound());
        mvc.perform(get("/api/produtos").header("X-Proxy-Secret", "segredo-do-proxy")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void fotoVaiParaOBancoESaiJuntoComOProduto() throws Exception {
        var admin = user("admin").roles("ADMIN");
        MvcResult criado = mvc.perform(post("/api/produtos").header("X-Proxy-Secret", "segredo-do-proxy")
                .with(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Louro\",\"categoria\":\"Ervas\",\"preco\":2}"))
                .andExpect(status().isCreated()).andReturn();
        Number id = JsonPath.read(criado.getResponse().getContentAsString(), "$.id");

        mvc.perform(multipart(HttpMethod.PUT, "/api/produtos/{id}/imagem", id)
                .file(new MockMultipartFile("arquivo", "f.png", "image/png", PNG))
                .header("X-Proxy-Secret", "segredo-do-proxy").with(admin).with(csrf()))
                .andExpect(status().isOk());
        assertThat(fotosNoBanco()).isEqualTo(1);

        mvc.perform(get("/api/produtos/{id}/imagem", id).header("X-Proxy-Secret", "segredo-do-proxy"))
                .andExpect(status().isOk()).andExpect(content().bytes(PNG));

        mvc.perform(delete("/api/produtos/{id}", id).header("X-Proxy-Secret", "segredo-do-proxy")
                .with(admin).with(csrf())).andExpect(status().isNoContent());
        assertThat(fotosNoBanco()).as("a foto e apagada depois do commit").isZero();
    }

    private int fotosNoBanco() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM arquivo_imagem", Integer.class);
    }
}
