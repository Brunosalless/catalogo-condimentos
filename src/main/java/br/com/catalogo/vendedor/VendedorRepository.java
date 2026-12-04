package br.com.catalogo.vendedor;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VendedorRepository extends JpaRepository<Vendedor, Long> {

    List<Vendedor> findAllByOrderByNomeAsc();

    List<Vendedor> findByAtivoTrueOrderByNomeAsc();

    Optional<Vendedor> findByWhatsapp(String whatsapp);
}
