package br.com.catalogo.imagem.fundo;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * No perfil de teste o modelo de IA nao existe: o endpoint deve responder 503 com mensagem clara,
 * para o painel cair na foto original em vez de quebrar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RemocaoDeFundoControllerTest {

    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3 };

    @Autowired
    private MockMvc mvc;

    @Test
    void semModeloInstaladoResponde503() throws Exception {
        mvc.perform(multipart("/api/imagens/remover-fundo")
                .file(new MockMultipartFile("arquivo", "foto.png", "image/png", PNG))
                .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Recurso indisponivel"));
    }

    @Test
    void exigeLoginNoPainel() throws Exception {
        mvc.perform(multipart("/api/imagens/remover-fundo")
                .file(new MockMultipartFile("arquivo", "foto.png", "image/png", PNG)).with(csrf()))
                .andExpect(status().isUnauthorized());
    }
}
