package br.com.catalogo.seguranca;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;

import br.com.catalogo.config.AppProperties;

/**
 * Regras de acesso:
 * <ul>
 * <li>catalogo publico: paginas, fotos e leitura da API (GET /api/**) sao livres;</li>
 * <li>painel: fica num endereco secreto (ADMIN_CAMINHO) e exige login com senha;</li>
 * <li>qualquer alteracao na API (POST/PUT/DELETE) exige estar logado no painel + token CSRF.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SegurancaConfig {

    /**
     * Content Security Policy: o navegador so executa scripts do proprio site, bloqueando injecao de
     * codigo de terceiros. Fontes do Google sao a unica origem externa permitida.
     */
    private static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
            "font-src 'self' https://fonts.gstatic.com",
            "img-src 'self' data: blob:",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    /*
     * O AutenticacaoAdmin (@Component) e registrado automaticamente pelo Spring Boot no gerenciador de
     * autenticacao. Nao registrar de novo aqui: seria chamado duas vezes e cada erro contaria em dobro.
     */
    @Bean
    SecurityFilterChain regrasDeSeguranca(HttpSecurity http, AppProperties properties) throws Exception {
        String painel = properties.admin().caminho();
        String login = painel + "/entrar";

        http
                .authorizeHttpRequests(regras -> regras
                        .requestMatchers(login).permitAll()
                        .requestMatchers(painel, painel + "/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        .anyRequest().permitAll())
                .formLogin(formulario -> formulario
                        .loginPage(login)
                        .loginProcessingUrl(login)
                        .usernameParameter("usuario")
                        .passwordParameter("senha")
                        .successHandler((requisicao, resposta, autenticado) -> resposta.setStatus(204))
                        .failureHandler((requisicao, resposta, erro) -> {
                            if (erro instanceof LoginBloqueadoException bloqueio) {
                                resposta.setHeader("Retry-After", String.valueOf(bloqueio.getSegundosRestantes()));
                                RespostaProblema.escrever(resposta, 429, "Muitas tentativas",
                                        "Login bloqueado temporariamente por excesso de tentativas.");
                                return;
                            }
                            esperarUmPouco(); // atrasa tentativas automaticas de adivinhar a senha
                            RespostaProblema.escrever(resposta, 401, "Acesso negado", "Senha incorreta.");
                        }))
                .logout(saida -> saida
                        .logoutUrl(painel + "/sair")
                        .deleteCookies("SALLES_SESSAO")
                        .logoutSuccessHandler((requisicao, resposta, autenticado) -> resposta.setStatus(204)))
                // CSRF para apps que chamam a API via JavaScript: token no cookie XSRF-TOKEN,
                // devolvido pelo painel no cabecalho X-XSRF-TOKEN. Outro site nao consegue ler o cookie.
                .csrf(csrf -> csrf.spa())
                .exceptionHandling(erros -> erros
                        .defaultAuthenticationEntryPointFor(
                                (requisicao, resposta, erro) -> RespostaProblema.escrever(resposta, 401,
                                        "Acesso negado", "Faça login no painel para continuar."),
                                PathPatternRequestMatcher.withDefaults().matcher("/api/**"))
                        .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint(login),
                                AnyRequestMatcher.INSTANCE)
                        .accessDeniedHandler((requisicao, resposta, erro) -> RespostaProblema.escrever(resposta,
                                403, "Acesso negado", "Sessão expirada ou requisição inválida. Recarregue a página.")))
                .headers(cabecalhos -> cabecalhos
                        .contentSecurityPolicy(politica -> politica.policyDirectives(CSP))
                        .referrerPolicy(referencia -> referencia.policy(ReferrerPolicy.SAME_ORIGIN))
                        .frameOptions(quadros -> quadros.deny()))
                .sessionManagement(sessao -> sessao.sessionFixation(fixacao -> fixacao.changeSessionId()));

        return http.build();
    }

    private static void esperarUmPouco() {
        try {
            Thread.sleep(400);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
