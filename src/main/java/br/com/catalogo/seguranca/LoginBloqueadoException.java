package br.com.catalogo.seguranca;

import org.springframework.security.core.AuthenticationException;

/**
 * Login temporariamente bloqueado por excesso de tentativas erradas (HTTP 429).
 */
public class LoginBloqueadoException extends AuthenticationException {

    private final long segundosRestantes;

    public LoginBloqueadoException(long segundosRestantes) {
        super("Muitas tentativas de login. Tente novamente mais tarde.");
        this.segundosRestantes = segundosRestantes;
    }

    public long getSegundosRestantes() {
        return segundosRestantes;
    }
}
