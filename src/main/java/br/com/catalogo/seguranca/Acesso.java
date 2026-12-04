package br.com.catalogo.seguranca;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Consulta se a requisicao atual e do administrador logado.
 */
public final class Acesso {

    private Acesso() {
    }

    public static boolean ehAdmin() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        return autenticacao != null && autenticacao.isAuthenticated()
                && autenticacao.getAuthorities().stream()
                        .anyMatch(papel -> AutenticacaoAdmin.PAPEL_ADMIN.equals(papel.getAuthority()));
    }
}
