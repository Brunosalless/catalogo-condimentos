package br.com.catalogo.cliente;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;


/**
 * Testa o cadastro de clientes (mercados) e a galeria de fotos pela API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClienteControllerTest {

    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3 };
    private static final byte[] JPG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 4, 5, 6 };

    private static final String MERCADO = """
            {"nome":"Mercado Bom Preco","cidade":"Campinas","endereco":"Rua A, 100",
             "descricao":"Parceiro desde 2020"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ClienteRepository repository;

    @BeforeEach
    void limparBanco() {
        repository.deleteAll();
    }

    @Test
    void cadastraAtualizaEExcluiCliente() throws Exception {
        long id = criar(MERCADO);

        mvc.perform(get("/api/clientes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Mercado Bom Preco"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.capaUrl").value(nullValue()))
                .andExpect(jsonPath("$.fotos", hasSize(0)));

        mvc.perform(admin(put("/api/clientes/{id}", id)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Mercado Central\",\"cidade\":\"Sumare\",\"ativo\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Mercado Central"))
                .andExpect(jsonPath("$.ativo").value(false));

        mvc.perform(get("/api/clientes").param("somenteAtivos", "true")).andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(admin(delete("/api/clientes/{id}", id))).andExpect(status().isNoContent());
        mvc.perform(get("/api/clientes/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void gerenciaGaleriaDeFotos() throws Exception {
        long id = criar(MERCADO);

        MvcResult resultado = mvc.perform(admin(enviarFotos(id, PNG, JPG)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotos", hasSize(2)))
                .andReturn();
        String json = resultado.getResponse().getContentAsString();
        Number primeira = JsonPath.read(json, "$.fotos[0].id");
        Number segunda = JsonPath.read(json, "$.fotos[1].id");
        String capaUrl = JsonPath.read(json, "$.capaUrl");

        // A primeira foto enviada vira a capa e pode ser baixada.
        mvc.perform(get(capaUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG));

        mvc.perform(admin(put("/api/clientes/{id}/fotos/{fotoId}/capa", id, segunda)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotos[0].id").value(segunda.intValue()))
                .andExpect(jsonPath("$.capaUrl").value("/api/clientes/%d/fotos/%d".formatted(id, segunda.longValue())));

        mvc.perform(admin(delete("/api/clientes/{id}/fotos/{fotoId}", id, primeira)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/clientes/{id}", id)).andExpect(jsonPath("$.fotos", hasSize(1)));
        mvc.perform(get("/api/clientes/{id}/fotos/{fotoId}", id, primeira)).andExpect(status().isNotFound());
    }

    @Test
    void respeitaLimiteDeFotos() throws Exception {
        long id = criar(MERCADO);
        byte[][] fotos = new byte[Cliente.MAX_FOTOS + 1][];
        java.util.Arrays.fill(fotos, PNG);

        mvc.perform(admin(enviarFotos(id, fotos)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Operacao nao permitida"));
        mvc.perform(get("/api/clientes/{id}", id)).andExpect(jsonPath("$.fotos", hasSize(0)));
    }

    @Test
    void rejeitaArquivoQueNaoEImagemSemGravarNenhuma() throws Exception {
        long id = criar(MERCADO);

        mvc.perform(admin(enviarFotos(id, PNG, "texto".getBytes())))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/clientes/{id}", id)).andExpect(jsonPath("$.fotos", hasSize(0)));
    }

    @Test
    void validaCamposEExigeSenha() throws Exception {
        mvc.perform(admin(post("/api/clientes")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.cidade").exists());

        mvc.perform(post("/api/clientes").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(MERCADO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listaEmOrdemAlfabetica() throws Exception {
        criar("{\"nome\":\"Zeca Mercearia\",\"cidade\":\"Campinas\"}");
        criar("{\"nome\":\"Atacadao Sul\",\"cidade\":\"Campinas\"}");

        mvc.perform(get("/api/clientes"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nome").value("Atacadao Sul"));
    }

    private long criar(String json) throws Exception {
        MvcResult resultado = mvc.perform(admin(post("/api/clientes"))
                .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private static MockMultipartHttpServletRequestBuilder enviarFotos(long id, byte[]... fotos) {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/clientes/{id}/fotos", id);
        List.of(fotos).forEach(foto -> request.file(new MockMultipartFile("arquivos", "foto", "image/png", foto)));
        return request;
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B admin(B request) {
        // Simula o administrador logado no painel, com o token CSRF que o painel envia.
        return request.with(user("admin").roles("ADMIN")).with(csrf());
    }
}
