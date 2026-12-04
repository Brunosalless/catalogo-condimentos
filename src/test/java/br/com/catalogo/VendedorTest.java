package br.com.catalogo;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import br.com.catalogo.vendedor.VendedorRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:vendedor;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VendedorTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private VendedorRepository repository;

    @BeforeEach
    void limpar() {
        repository.deleteAll();
    }

    @Test
    void cadastraNormalizaONumeroAtualizaEExclui() throws Exception {
        long id = criar("{\"nome\":\"Maria\",\"whatsapp\":\"(62) 99999-1111\"}");

        mvc.perform(get("/api/vendedores"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].whatsapp").value("5562999991111"));

        mvc.perform(admin(put("/api/vendedores/{id}", id)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Maria S.\",\"whatsapp\":\"+55 62 99999-1111\",\"ativo\":false}"))
                .andExpect(status().isOk());

        // Oculto: some para o visitante, continua visivel no painel.
        mvc.perform(get("/api/vendedores")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/vendedores").with(user("admin").roles("ADMIN"))).andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(admin(delete("/api/vendedores/{id}", id))).andExpect(status().isNoContent());
    }

    @Test
    void recusaNumeroRepetidoOuInvalido() throws Exception {
        criar("{\"nome\":\"Maria\",\"whatsapp\":\"62999991111\"}");

        mvc.perform(admin(post("/api/vendedores")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Joao\",\"whatsapp\":\"5562999991111\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString("Maria")));
        mvc.perform(admin(post("/api/vendedores")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Joao\",\"whatsapp\":\"123\"}"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void visitanteNaoPodeCadastrar() throws Exception {
        mvc.perform(post("/api/vendedores").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Intruso\",\"whatsapp\":\"62999992222\"}"))
                .andExpect(status().isUnauthorized());
    }

    private long criar(String json) throws Exception {
        MvcResult resultado = mvc.perform(admin(post("/api/vendedores"))
                .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn();
        Number id = JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B admin(B request) {
        return request.with(user("admin").roles("ADMIN")).with(csrf());
    }
}
