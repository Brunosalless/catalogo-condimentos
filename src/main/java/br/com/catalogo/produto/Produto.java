package br.com.catalogo.produto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Produto (condimento) exibido no catalogo.
 * Os dados so mudam pelos metodos de dominio, sem setters publicos.
 */
@Entity
@Table(name = "produto")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 1000)
    private String descricao;

    @Column(nullable = false, length = 60)
    private String categoria;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal preco;

    @Column(nullable = false, length = 30)
    private String unidade;

    @Column(nullable = false)
    private boolean ativo;

    /** Quantas unidades vem no pacote vendido (1 = vendido por unidade). */
    @Column(name = "unidades_por_pacote", nullable = false)
    private int unidadesPorPacote = RegraDePacote.UNIDADE;

    @Column(name = "imagem_arquivo")
    private String imagemArquivo;

    @Column(name = "imagem_content_type", length = 50)
    private String imagemContentType;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    /** Exigido pelo JPA. */
    protected Produto() {
    }

    public Produto(String nome, String descricao, String categoria, BigDecimal preco, String unidade,
            boolean ativo, int unidadesPorPacote) {
        atualizarDados(nome, descricao, categoria, preco, unidade, ativo, unidadesPorPacote);
    }

    public void atualizarDados(String nome, String descricao, String categoria, BigDecimal preco,
            String unidade, boolean ativo, int unidadesPorPacote) {
        if (unidadesPorPacote < 1) {
            throw new IllegalArgumentException("Unidades por pacote deve ser pelo menos 1");
        }
        this.nome = Objects.requireNonNull(nome).strip();
        this.descricao = descricao == null ? "" : descricao.strip();
        this.categoria = Objects.requireNonNull(categoria).strip();
        this.preco = Objects.requireNonNull(preco);
        this.unidade = unidade == null ? "" : unidade.strip();
        this.ativo = ativo;
        this.unidadesPorPacote = unidadesPorPacote;
    }

    /** Preco de um pacote (preco unitario x unidades do pacote). */
    public BigDecimal precoDoPacote() {
        return preco.multiply(BigDecimal.valueOf(unidadesPorPacote));
    }

    /**
     * Troca a foto do produto.
     *
     * @return o arquivo da foto anterior (para ser excluido) ou null
     */
    public String definirImagem(String arquivo, String contentType) {
        String anterior = this.imagemArquivo;
        this.imagemArquivo = Objects.requireNonNull(arquivo);
        this.imagemContentType = Objects.requireNonNull(contentType);
        this.atualizadoEm = Instant.now();
        return anterior;
    }

    /**
     * Remove a foto do produto.
     *
     * @return o arquivo da foto removida (para ser excluido) ou null
     */
    public String removerImagem() {
        String anterior = this.imagemArquivo;
        this.imagemArquivo = null;
        this.imagemContentType = null;
        this.atualizadoEm = Instant.now();
        return anterior;
    }

    public boolean possuiImagem() {
        return imagemArquivo != null;
    }

    @PrePersist
    void aoCriar() {
        criadoEm = Instant.now();
        atualizadoEm = criadoEm;
    }

    @PreUpdate
    void aoAtualizar() {
        atualizadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCategoria() {
        return categoria;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public String getUnidade() {
        return unidade;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public int getUnidadesPorPacote() {
        return unidadesPorPacote;
    }

    public String getImagemArquivo() {
        return imagemArquivo;
    }

    public String getImagemContentType() {
        return imagemContentType;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
