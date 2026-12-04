package br.com.catalogo.comum;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * Formato estavel de resposta paginada (evita expor a estrutura interna do Page do Spring).
 */
public record PaginaResponse<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas) {

    public static <T> PaginaResponse<T> de(Page<T> page) {
        return new PaginaResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
