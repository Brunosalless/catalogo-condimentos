package br.com.catalogo.seguranca;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class ProtecaoForcaBrutaTest {

    /** Relogio controlado pelo teste. */
    private static final class RelogioFalso extends Clock {
        private Instant agora = Instant.parse("2026-11-11T12:00:00Z");

        void avancar(Duration tempo) {
            agora = agora.plus(tempo);
        }

        @Override
        public Instant instant() {
            return agora;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zona) {
            return this;
        }
    }

    private final RelogioFalso relogio = new RelogioFalso();
    private final ProtecaoForcaBruta protecao = new ProtecaoForcaBruta(relogio);

    @Test
    void bloqueiaOIpDepoisDeCincoErrosEDesbloqueiaDepoisDoPrazo() {
        for (int i = 0; i < ProtecaoForcaBruta.MAXIMO_POR_IP; i++) {
            protecao.verificar("1.1.1.1");
            protecao.registrarFalha("1.1.1.1");
        }
        assertThatThrownBy(() -> protecao.verificar("1.1.1.1")).isInstanceOf(LoginBloqueadoException.class);
        assertThatCode(() -> protecao.verificar("2.2.2.2")).as("outro IP nao e afetado").doesNotThrowAnyException();

        relogio.avancar(ProtecaoForcaBruta.BLOQUEIO.plusSeconds(1));
        assertThatCode(() -> protecao.verificar("1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void errosEspacadosForaDaJanelaNaoBloqueiam() {
        for (int i = 0; i < ProtecaoForcaBruta.MAXIMO_POR_IP + 3; i++) {
            protecao.registrarFalha("1.1.1.1");
            relogio.avancar(Duration.ofMinutes(5)); // 1 erro a cada 5 min: nunca 5 dentro de 15 min
        }
        assertThatCode(() -> protecao.verificar("1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void loginCertoZeraOsErrosDoIp() {
        for (int i = 0; i < ProtecaoForcaBruta.MAXIMO_POR_IP - 1; i++) {
            protecao.registrarFalha("1.1.1.1");
        }
        protecao.registrarSucesso("1.1.1.1");
        protecao.registrarFalha("1.1.1.1");
        assertThatCode(() -> protecao.verificar("1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void ataqueDistribuidoPorVariosIpsAtivaOBloqueioGeral() {
        // Cada IP erra so uma vez (nao bloqueia por IP), mas o total passa do limite geral.
        for (int i = 0; i < ProtecaoForcaBruta.MAXIMO_GERAL; i++) {
            protecao.registrarFalha("10.0.0." + i);
        }
        assertThatThrownBy(() -> protecao.verificar("200.200.200.200"))
                .isInstanceOf(LoginBloqueadoException.class);
    }
}
