package br.com.catalogo.produto.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.catalogo.produto.Produto;

/**
 * Produto devolvido pela API.
 */
public record ProdutoResponse(
        Long id,
        String nome,
        String descricao,
        String categoria,
        BigDecimal preco,
        String unidade,
        boolean ativo,
        int unidadesPorPacote,
        BigDecimal precoPacote,
        String imagemUrl,
        Instant criadoEm,
        Instant atualizadoEm) {

    public static ProdutoResponse de(Produto produto) {
        return new ProdutoResponse(
                produto.getId(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getCategoria(),
                produto.getPreco(),
                produto.getUnidade(),
                produto.isAtivo(),
                produto.getUnidadesPorPacote(),
                produto.precoDoPacote(),
                urlDaImagem(produto),
                produto.getCriadoEm(),
                produto.getAtualizadoEm());
    }

    /** O parametro "v" muda quando a foto e trocada, evitando cache antigo no navegador. */
    private static String urlDaImagem(Produto produto) {
        if (!produto.possuiImagem()) {
            return null;
        }
        return "/api/produtos/%d/imagem?v=%d".formatted(produto.getId(), produto.getAtualizadoEm().toEpochMilli());
    }
}
