package br.com.catalogo.seguranca;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import br.com.catalogo.config.AppProperties;

/**
 * Entrega as telas do painel a partir de "classpath:/painel" (fora da pasta publica "static").
 * Assim nem o HTML nem o JavaScript do painel ficam acessiveis a quem nao fez login;
 * apenas a tela de login e publica (e so para quem conhece o endereco secreto).
 */
@Controller
public class PainelController {

    private static final Pattern SCRIPT_DO_PAINEL = Pattern.compile("admin(-[a-z]+)?\\.js");
    private static final MediaType JAVASCRIPT = MediaType.parseMediaType("text/javascript;charset=UTF-8");
    private static final MediaType HTML = MediaType.parseMediaType("text/html;charset=UTF-8");

    private final String paginaLogin;
    private final String paginaPainel;

    public PainelController(AppProperties properties) {
        String caminho = properties.admin().caminho();
        this.paginaLogin = ler("painel/entrar.html").replace("{{PAINEL}}", caminho);
        this.paginaPainel = ler("painel/admin.html").replace("{{PAINEL}}", caminho);
    }

    /** Tela de login. Ler o token gera o cookie XSRF-TOKEN que o formulario precisa enviar. */
    @GetMapping("${app.admin.caminho}/entrar")
    public ResponseEntity<String> login(CsrfToken csrf) {
        csrf.getToken();
        return privado(HTML).body(paginaLogin);
    }

    @GetMapping("${app.admin.caminho}")
    public ResponseEntity<String> painel(CsrfToken csrf) {
        csrf.getToken();
        return privado(HTML).body(paginaPainel);
    }

    @GetMapping("${app.admin.caminho}/assets/{arquivo}")
    public ResponseEntity<String> script(@PathVariable String arquivo) {
        // Lista fechada de nomes: impede pedir qualquer outro arquivo do servidor.
        if (!SCRIPT_DO_PAINEL.matcher(arquivo).matches()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        ClassPathResource recurso = new ClassPathResource("painel/js/" + arquivo);
        if (!recurso.exists()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return privado(JAVASCRIPT).body(ler("painel/js/" + arquivo));
    }

    /** Sem cache e fora dos buscadores: o painel nao deve ficar guardado nem indexado. */
    private static ResponseEntity.BodyBuilder privado(MediaType tipo) {
        return ResponseEntity.ok()
                .contentType(tipo)
                .cacheControl(CacheControl.noStore())
                .header("X-Robots-Tag", "noindex, nofollow");
    }

    private static String ler(String caminho) {
        try {
            return new ClassPathResource(caminho).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Arquivo do painel ausente: " + caminho, e);
        }
    }
}
