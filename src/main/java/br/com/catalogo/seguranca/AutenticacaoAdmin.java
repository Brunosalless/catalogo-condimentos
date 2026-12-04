package br.com.catalogo.seguranca;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

import br.com.catalogo.config.AppProperties;

/**
 * Confere a senha do painel (definida em ADMIN_SENHA no .env), aplicando a protecao contra forca bruta.
 */
@Component
public class AutenticacaoAdmin implements AuthenticationProvider {

    public static final String PAPEL_ADMIN = "ROLE_ADMIN";
    private static final Logger log = LoggerFactory.getLogger(AutenticacaoAdmin.class);

    private final byte[] resumoDaSenha;
    private final ProtecaoForcaBruta protecao;

    public AutenticacaoAdmin(AppProperties properties, ProtecaoForcaBruta protecao) {
        AppProperties.Admin admin = properties.admin();
        this.resumoDaSenha = admin.senhaConfigurada() ? sha256(admin.senha()) : null;
        this.protecao = protecao;
        if (resumoDaSenha == null) {
            log.warn("ADMIN_SENHA nao definida: o painel administrativo esta DESATIVADO.");
        }
    }

    @Override
    public Authentication authenticate(Authentication tentativa) {
        String ip = tentativa.getDetails() instanceof WebAuthenticationDetails detalhes
                ? detalhes.getRemoteAddress()
                : "desconhecido";
        protecao.verificar(ip);

        String informada = tentativa.getCredentials() == null ? "" : tentativa.getCredentials().toString();
        // Compara resumos de tamanho fixo em tempo constante: nao revela a senha pelo tempo de resposta.
        if (resumoDaSenha == null || !MessageDigest.isEqual(resumoDaSenha, sha256(informada))) {
            protecao.registrarFalha(ip);
            log.warn("Senha incorreta no login do painel (IP {})", ip);
            throw new BadCredentialsException("Senha incorreta");
        }

        protecao.registrarSucesso(ip);
        log.info("Login no painel (IP {})", ip);
        return UsernamePasswordAuthenticationToken.authenticated("admin", null,
                List.of(new SimpleGrantedAuthority(PAPEL_ADMIN)));
    }

    @Override
    public boolean supports(Class<?> tipo) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(tipo);
    }

    private static byte[] sha256(String texto) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
