package br.com.catalogo.nuvem;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Usado quando o back-end fica atras de um proxy (Cloudflare):
 * <ul>
 * <li>so atende quem envia o segredo combinado, entao ninguem pula o proxy acessando o Render direto;</li>
 * <li>passa a considerar o IP real do visitante (informado pelo proxy), para o bloqueio de senha errada
 * atingir o atacante e nao o proxy.</li>
 * </ul>
 */
class FiltroDoProxy extends OncePerRequestFilter {

    static final String CABECALHO_SEGREDO = "X-Proxy-Secret";
    static final String CABECALHO_IP = "X-Cliente-IP";
    /** O Render chama este endereco direto para saber se o servidor esta vivo. */
    private static final String VERIFICACAO_DE_SAUDE = "/actuator/health";

    private final byte[] segredo;

    FiltroDoProxy(String segredo) {
        this.segredo = segredo.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        if (VERIFICACAO_DE_SAUDE.equals(requisicao.getRequestURI())) {
            cadeia.doFilter(requisicao, resposta);
            return;
        }
        String informado = requisicao.getHeader(CABECALHO_SEGREDO);
        if (informado == null || !MessageDigest.isEqual(segredo, informado.getBytes(StandardCharsets.UTF_8))) {
            resposta.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String ip = requisicao.getHeader(CABECALHO_IP);
        if (ip == null || ip.isBlank()) {
            cadeia.doFilter(requisicao, resposta);
            return;
        }
        cadeia.doFilter(new HttpServletRequestWrapper(requisicao) {
            @Override
            public String getRemoteAddr() {
                return ip;
            }
        }, resposta);
    }
}
