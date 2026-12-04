package br.com.catalogo.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Bloqueia tentativas repetidas de adivinhar a senha do painel.
 * <ul>
 * <li>por endereco (IP): 5 erros em 15 min bloqueiam aquele IP por 15 min;</li>
 * <li>geral: 30 erros em 15 min (vindos de qualquer lugar) bloqueiam o login por 15 min.
 * Protege contra ataques que trocam de IP a cada tentativa.</li>
 * </ul>
 * Fica em memoria: reiniciar o servidor zera os contadores.
 */
@Component
public class ProtecaoForcaBruta {

    static final int MAXIMO_POR_IP = 5;
    static final int MAXIMO_GERAL = 30;
    static final Duration JANELA = Duration.ofMinutes(15);
    static final Duration BLOQUEIO = Duration.ofMinutes(15);

    private final Clock relogio;
    private final Map<String, Deque<Instant>> falhasPorIp = new HashMap<>();
    private final Map<String, Instant> bloqueadoAtePorIp = new HashMap<>();
    private final Deque<Instant> falhasGerais = new ArrayDeque<>();
    private Instant bloqueioGeralAte = Instant.MIN;

    public ProtecaoForcaBruta() {
        this(Clock.systemUTC());
    }

    ProtecaoForcaBruta(Clock relogio) {
        this.relogio = relogio;
    }

    /** @throws LoginBloqueadoException se o IP (ou o login como um todo) estiver bloqueado */
    public synchronized void verificar(String ip) {
        Instant agora = relogio.instant();
        Instant ate = bloqueioGeralAte;
        Instant ateDoIp = bloqueadoAtePorIp.getOrDefault(ip, Instant.MIN);
        if (ateDoIp.isAfter(ate)) {
            ate = ateDoIp;
        }
        if (ate.isAfter(agora)) {
            throw new LoginBloqueadoException(Duration.between(agora, ate).toSeconds() + 1);
        }
    }

    public synchronized void registrarFalha(String ip) {
        Instant agora = relogio.instant();
        limparAntigos(agora);

        Deque<Instant> falhas = falhasPorIp.computeIfAbsent(ip, chave -> new ArrayDeque<>());
        falhas.addLast(agora);
        if (falhas.size() >= MAXIMO_POR_IP) {
            bloqueadoAtePorIp.put(ip, agora.plus(BLOQUEIO));
            falhas.clear();
        }

        falhasGerais.addLast(agora);
        if (falhasGerais.size() >= MAXIMO_GERAL) {
            bloqueioGeralAte = agora.plus(BLOQUEIO);
            falhasGerais.clear();
        }
    }

    public synchronized void registrarSucesso(String ip) {
        falhasPorIp.remove(ip);
        bloqueadoAtePorIp.remove(ip);
    }

    /** Descarta registros fora da janela, para a memoria nao crescer sem limite. */
    private void limparAntigos(Instant agora) {
        Instant limite = agora.minus(JANELA);
        falhasPorIp.values().forEach(falhas -> {
            while (!falhas.isEmpty() && falhas.peekFirst().isBefore(limite)) {
                falhas.pollFirst();
            }
        });
        falhasPorIp.values().removeIf(Deque::isEmpty);
        bloqueadoAtePorIp.values().removeIf(ate -> ate.isBefore(agora));
        while (!falhasGerais.isEmpty() && falhasGerais.peekFirst().isBefore(limite)) {
            falhasGerais.pollFirst();
        }
    }
}
