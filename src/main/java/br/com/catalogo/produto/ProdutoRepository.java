package br.com.catalogo.produto;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<Produto, Long>, JpaSpecificationExecutor<Produto> {

    @Query("""
            select distinct p.categoria from Produto p
            where (:somenteAtivos = false or p.ativo = true)
            order by p.categoria
            """)
    List<String> listarCategorias(@Param("somenteAtivos") boolean somenteAtivos);
}
