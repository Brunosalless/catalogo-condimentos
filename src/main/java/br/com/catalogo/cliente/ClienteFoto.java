package br.com.catalogo.cliente;

import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * Foto de um cliente (mercado). A foto de menor "ordem" e a capa.
 */
@Entity
@Table(name = "cliente_foto")
public class ClienteFoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Column(nullable = false)
    private String arquivo;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(nullable = false)
    private int ordem;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    /** Exigido pelo JPA. */
    protected ClienteFoto() {
    }

    ClienteFoto(Cliente cliente, String arquivo, String contentType, int ordem) {
        this.cliente = Objects.requireNonNull(cliente);
        this.arquivo = Objects.requireNonNull(arquivo);
        this.contentType = Objects.requireNonNull(contentType);
        this.ordem = ordem;
    }

    void alterarOrdem(int ordem) {
        this.ordem = ordem;
    }

    @PrePersist
    void aoCriar() {
        criadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getArquivo() {
        return arquivo;
    }

    public String getContentType() {
        return contentType;
    }

    public int getOrdem() {
        return ordem;
    }
}
