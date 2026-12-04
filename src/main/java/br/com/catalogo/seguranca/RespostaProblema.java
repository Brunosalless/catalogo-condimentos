package br.com.catalogo.seguranca;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Escreve respostas de erro de seguranca no mesmo formato Problem Details (RFC 9457) do resto da API.
 * (Os filtros de seguranca rodam antes do Spring MVC, por isso nao passam pelo GlobalExceptionHandler.)
 */
final class RespostaProblema {

    private RespostaProblema() {
    }

    static void escrever(HttpServletResponse resposta, int status, String titulo, String detalhe) throws IOException {
        resposta.setStatus(status);
        resposta.setContentType("application/problem+json;charset=UTF-8");
        resposta.getWriter().write("{\"status\":%d,\"title\":\"%s\",\"detail\":\"%s\"}"
                .formatted(status, json(titulo), json(detalhe)));
    }

    private static String json(String texto) {
        StringBuilder saida = new StringBuilder(texto.length() + 8);
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> saida.append("\\\"");
                case '\\' -> saida.append("\\\\");
                case '\n' -> saida.append("\\n");
                case '\r' -> saida.append("\\r");
                case '\t' -> saida.append("\\t");
                default -> {
                    if (c < 0x20) {
                        saida.append("\\u%04x".formatted((int) c));
                    } else {
                        saida.append(c);
                    }
                }
            }
        }
        return saida.toString();
    }
}
