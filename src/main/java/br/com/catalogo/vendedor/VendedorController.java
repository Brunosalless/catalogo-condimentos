package br.com.catalogo.vendedor;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.catalogo.seguranca.Acesso;
import jakarta.validation.Valid;

/**
 * Endpoints REST dos vendedores.
 * A lista e publica (o carrinho precisa dela); alteracoes exigem login no painel (ver SegurancaConfig).
 */
@RestController
@RequestMapping("/api/vendedores")
public class VendedorController {

    private final VendedorService service;

    public VendedorController(VendedorService service) {
        this.service = service;
    }

    @GetMapping
    public List<VendedorResponse> listar() {
        // Visitantes so enxergam vendedores ativos.
        return service.listar(!Acesso.ehAdmin());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VendedorResponse criar(@Valid @RequestBody VendedorRequest request) {
        return service.criar(request);
    }

    @PutMapping("/{id}")
    public VendedorResponse atualizar(@PathVariable Long id, @Valid @RequestBody VendedorRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
