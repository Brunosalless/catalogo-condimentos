package br.com.catalogo.produto.dto;

/**
 * Filtros opcionais da listagem de produtos.
 */
public record FiltroProduto(String busca, String categoria, boolean somenteAtivos) {
}
