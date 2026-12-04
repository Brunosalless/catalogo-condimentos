package br.com.catalogo.produto;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;


/**
 * Testa o CRUD completo pela API, com banco H2 em memoria.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProdutoControllerTest {

    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3 };

    private static final String PIMENTA = """
            {"nome":"Pimenta do Reino","descricao":"Moida na hora","categoria":"Pimentas",
             "preco":12.50,"unidade":"Pote 100g"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProdutoRepository repository;

    @BeforeEach
    void limparBanco() {
        repository.deleteAll();
    }

    @Test
    void cadastraConsultaAtualizaEExcluiProduto() throws Exception {
        long id = criar(PIMENTA);

        mvc.perform(get("/api/produtos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Pimenta do Reino"))
                .andExpect(jsonPath("$.preco").value(12.50))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.imagemUrl").value(nullValue()));

        mvc.perform(admin(put("/api/produtos/{id}", id)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nome":"Pimenta Preta","categoria":"Pimentas","preco":14.90,"ativo":false}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Pimenta Preta"))
                .andExpect(jsonPath("$.ativo").value(false));

        mvc.perform(admin(delete("/api/produtos/{id}", id))).andExpect(status().isNoContent());
        mvc.perform(get("/api/produtos/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void enviaBaixaERemoveFoto() throws Exception {
        long id = criar(PIMENTA);
        MockMultipartFile foto = new MockMultipartFile("arquivo", "foto.png", "image/png", PNG);

        MvcResult resultado = mvc.perform(admin(multipart(HttpMethod.PUT, "/api/produtos/{id}/imagem", id).file(foto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagemUrl").value(containsString("/api/produtos/" + id + "/imagem")))
                .andReturn();
        String url = JsonPath.read(resultado.getResponse().getContentAsString(), "$.imagemUrl");

        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG));

        mvc.perform(admin(delete("/api/produtos/{id}/imagem", id))).andExpect(status().isNoContent());
        mvc.perform(get("/api/produtos/{id}/imagem", id)).andExpect(status().isNotFound());
    }

    @Test
    void rejeitaArquivoQueNaoEImagem() throws Exception {
        long id = criar(PIMENTA);
        MockMultipartFile falso = new MockMultipartFile("arquivo", "foto.png", "image/png",
                "nao sou imagem".getBytes(StandardCharsets.UTF_8));

        mvc.perform(admin(multipart(HttpMethod.PUT, "/api/produtos/{id}/imagem", id).file(falso)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Imagem invalida"));
    }

    @Test
    void validaCamposObrigatorios() throws Exception {
        mvc.perform(admin(post("/api/produtos")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"\",\"preco\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.categoria").exists())
                .andExpect(jsonPath("$.erros.preco").exists());
    }

    @Test
    void exigeLoginParaAlterarMasNaoParaConsultar() throws Exception {
        // Sem login: 401.
        mvc.perform(post("/api/produtos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(PIMENTA))
                .andExpect(status().isUnauthorized());
        // Logado, mas sem o token CSRF (ex.: requisicao forjada por outro site): 403.
        mvc.perform(post("/api/produtos").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(PIMENTA))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/produtos")).andExpect(status().isOk());
    }

    @Test
    void filtraPorBuscaCategoriaEAtivos() throws Exception {
        criar(PIMENTA);
        criar("""
                {"nome":"Paprica Defumada","categoria":"Paprica","preco":9.90,"ativo":false}
                """);
        criar("""
                {"nome":"Oregano","categoria":"Ervas","preco":5.00}
                """);

        mvc.perform(get("/api/produtos").param("busca", "PIMENTA"))
                .andExpect(jsonPath("$.conteudo", hasSize(1)))
                .andExpect(jsonPath("$.conteudo[0].nome").value("Pimenta do Reino"));

        mvc.perform(get("/api/produtos").param("categoria", "Ervas"))
                .andExpect(jsonPath("$.conteudo", hasSize(1)));

        mvc.perform(get("/api/produtos").param("somenteAtivos", "true"))
                .andExpect(jsonPath("$.totalElementos").value(2));

        mvc.perform(get("/api/produtos/categorias").param("somenteAtivos", "true"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0]").value("Ervas"));
    }

    @Test
    void calculaPacotePelaRegraOuUsaValorInformado() throws Exception {
        // PIMENTA e "Pote 100g": pela regra, pacote com 5 unidades de R$ 12,50.
        long id = criar(PIMENTA);
        mvc.perform(get("/api/produtos/{id}", id))
                .andExpect(jsonPath("$.unidadesPorPacote").value(5))
                .andExpect(jsonPath("$.precoPacote").value(62.50));

        // Valor informado no painel tem prioridade sobre a regra.
        mvc.perform(admin(put("/api/produtos/{id}", id)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nome":"Pimenta do Reino","categoria":"Pimentas","preco":12.50,
                         "unidade":"Pote 100g","unidadesPorPacote":3}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidadesPorPacote").value(3))
                .andExpect(jsonPath("$.precoPacote").value(37.50));

        mvc.perform(admin(post("/api/produtos")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Oregano\",\"categoria\":\"Ervas\",\"preco\":4,\"unidadesPorPacote\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.unidadesPorPacote").exists());
    }

    @Test
    void retorna404ParaProdutoInexistente() throws Exception {
        mvc.perform(get("/api/produtos/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso nao encontrado"));
    }

    private long criar(String json) throws Exception {
        MvcResult resultado = mvc.perform(admin(post("/api/produtos"))
                .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        Number id = JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B admin(B request) {
        // Simula o administrador logado no painel, com o token CSRF que o painel envia.
        return request.with(user("admin").roles("ADMIN")).with(csrf());
    }
}
