package br.com.catalogo.cliente;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    /** Carrega as fotos junto, evitando uma consulta extra por cliente (N+1). */
    @EntityGraph(attributePaths = "fotos")
    List<Cliente> findAllByOrderByNomeAsc();

    @EntityGraph(attributePaths = "fotos")
    List<Cliente> findByAtivoTrueOrderByNomeAsc();
}
