package br.com.catalogo.produto;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import br.com.catalogo.produto.dto.FiltroProduto;

/**
 * Monta a consulta de produtos a partir dos filtros opcionais da tela.
 */
final class ProdutoSpecifications {

    private ProdutoSpecifications() {
    }

    static Specification<Produto> comFiltro(FiltroProduto filtro) {
        // Filtros nao informados retornam null e sao ignorados.
        List<Specification<Produto>> filtros = Stream.of(
                nomeOuDescricaoContem(filtro.busca()),
                categoriaIgual(filtro.categoria()),
                filtro.somenteAtivos() ? somenteAtivos() : null)
                .filter(Objects::nonNull)
                .toList();
        return Specification.allOf(filtros);
    }

    private static Specification<Produto> nomeOuDescricaoContem(String busca) {
        if (!StringUtils.hasText(busca)) {
            return null;
        }
        String termo = "%" + escaparLike(busca.strip().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("nome")), termo, '\\'),
                cb.like(cb.lower(root.get("descricao")), termo, '\\'));
    }

    private static Specification<Produto> categoriaIgual(String categoria) {
        if (!StringUtils.hasText(categoria)) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("categoria"), categoria.strip());
    }

    private static Specification<Produto> somenteAtivos() {
        return (root, query, cb) -> cb.isTrue(root.get("ativo"));
    }

    /** Evita que % e _ digitados pelo usuario virem curingas na busca. */
    private static String escaparLike(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
