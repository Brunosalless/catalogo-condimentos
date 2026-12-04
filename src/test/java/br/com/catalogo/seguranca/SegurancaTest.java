package br.com.catalogo.seguranca;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

/**
 * Painel escondido e protegido. No perfil de teste: caminho "/painel-teste" e senha "senha-de-teste".
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaTest {

    private static final String PAINEL = "/painel-teste";
    private static final String SENHA = "senha-de-teste";
    /** Cada teste usa um IP diferente para os bloqueios de um nao afetarem o outro. */
    private static final AtomicInteger PROXIMO_IP = new AtomicInteger(1);

    @Autowired
    private MockMvc mvc;

    private static RequestPostProcessor ip(String endereco) {
        return requisicao -> {
            requisicao.setRemoteAddr(endereco);
            return requisicao;
        };
    }

    private static String novoIp() {
        return "10.1.0." + PROXIMO_IP.getAndIncrement();
    }

    private static MockHttpServletRequestBuilder login(String senha, String ipOrigem) {
        return post(PAINEL + "/entrar").with(csrf()).with(ip(ipOrigem))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("usuario", "admin").param("senha", senha);
    }

    // ---------- Painel escondido ----------

    @Test
    void enderecosAntigosDoPainelNaoExistemMais() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isNotFound());
        mvc.perform(get("/admin.html")).andExpect(status().isNotFound());
        mvc.perform(get("/js/admin.js")).andExpect(status().isNotFound());
        mvc.perform(get("/js/admin-produtos.js")).andExpect(status().isNotFound());
    }

    @Test
    void painelSemLoginLevaParaATelaDeLogin() throws Exception {
        mvc.perform(get(PAINEL)).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(PAINEL + "/entrar"));
        mvc.perform(get(PAINEL + "/assets/admin.js")).andExpect(status().is3xxRedirection());
    }

    /*
     * O cookie XSRF-TOKEN nao e conferido aqui: o MockMvc do spring-security-test troca o repositorio de
     * tokens CSRF por um de teste. Ele foi verificado no servidor real (GET da tela de login devolve
     * "Set-Cookie: XSRF-TOKEN=...").
     */
    @Test
    void telaDeLoginEPublicaSemCacheENaoExpoeOPainel() throws Exception {
        mvc.perform(get(PAINEL + "/entrar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-painel=\"" + PAINEL + "\"")))
                .andExpect(content().string(not(containsString("admin.js"))))
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(header().string("X-Robots-Tag", containsString("noindex")));
    }

    @Test
    void scriptsDoPainelSoParaQuemEstaLogadoESoDaListaPermitida() throws Exception {
        var admin = user("admin").roles("ADMIN");
        mvc.perform(get(PAINEL).with(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString(PAINEL + "/assets/admin.js")));
        mvc.perform(get(PAINEL + "/assets/admin-produtos.js").with(admin)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")));
        mvc.perform(get(PAINEL + "/assets/application.properties").with(admin)).andExpect(status().isNotFound());
        mvc.perform(get(PAINEL + "/assets/naoexiste.js").with(admin)).andExpect(status().isNotFound());
    }

    // ---------- Login ----------

    @Test
    void loginComSenhaCertaAbreOPainelESairEncerraASessao() throws Exception {
        MvcResult resultado = mvc.perform(login(SENHA, novoIp())).andExpect(status().isNoContent()).andReturn();
        MockHttpSession sessao = (MockHttpSession) resultado.getRequest().getSession(false);

        mvc.perform(get(PAINEL).session(sessao)).andExpect(status().isOk());

        mvc.perform(post(PAINEL + "/sair").session(sessao).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get(PAINEL).session(sessao)).andExpect(status().is3xxRedirection());
    }

    @Test
    void loginComSenhaErradaEhRecusado() throws Exception {
        mvc.perform(login("errada", novoIp()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Senha incorreta."));
    }

    @Test
    void loginSemTokenCsrfEhRecusado() throws Exception {
        mvc.perform(post(PAINEL + "/entrar").with(ip(novoIp()))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("senha", SENHA))
                .andExpect(status().isForbidden());
    }

    @Test
    void cincoErrosBloqueiamOIpMesmoComASenhaCerta() throws Exception {
        String atacante = novoIp();
        for (int i = 0; i < ProtecaoForcaBruta.MAXIMO_POR_IP; i++) {
            mvc.perform(login("chute-" + i, atacante)).andExpect(status().isUnauthorized());
        }
        mvc.perform(login(SENHA, atacante))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));

        // Quem esta em outro IP continua conseguindo entrar.
        mvc.perform(login(SENHA, novoIp())).andExpect(status().isNoContent());
    }

    // ---------- API e cabecalhos ----------

    @Test
    void visitanteNaoVeProdutoOculto() throws Exception {
        MvcResult criado = mvc.perform(post("/api/produtos").with(user("admin").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Item secreto\",\"categoria\":\"Testes\",\"preco\":1,\"ativo\":false}"))
                .andExpect(status().isCreated()).andReturn();
        Number id = JsonPath.read(criado.getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/produtos/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/produtos").param("busca", "Item secreto"))
                .andExpect(jsonPath("$.totalElementos").value(0));
        mvc.perform(get("/api/produtos/categorias")).andExpect(content().string(not(containsString("Testes"))));

        mvc.perform(get("/api/produtos/{id}", id).with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void paginasSaemComCabecalhosDeSeguranca() throws Exception {
        mvc.perform(get("/"))
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self'")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
