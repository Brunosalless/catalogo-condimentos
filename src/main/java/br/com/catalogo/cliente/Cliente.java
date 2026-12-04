package br.com.catalogo.cliente;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;
import br.com.catalogo.comum.excecao.RegraNegocioException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Cliente (mercado) que revende os produtos, exibido na aba "Nossos clientes".
 */
@Entity
@Table(name = "cliente")
public class Cliente {

    public static final int MAX_FOTOS = 12;

    /** Ordem de exibicao das fotos: a primeira e a capa. */
    static final Comparator<ClienteFoto> ORDEM_DAS_FOTOS =
            Comparator.comparingInt(ClienteFoto::getOrdem).thenComparing(ClienteFoto::getId,
                    Comparator.nullsLast(Comparator.naturalOrder()));

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 80)
    private String cidade;

    @Column(nullable = false, length = 200)
    private String endereco;

    @Column(nullable = false, length = 1000)
    private String descricao;

    @Column(nullable = false)
    private boolean ativo;

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ClienteFoto> fotos = new ArrayList<>();

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    /** Exigido pelo JPA. */
    protected Cliente() {
    }

    public Cliente(String nome, String cidade, String endereco, String descricao, boolean ativo) {
        atualizarDados(nome, cidade, endereco, descricao, ativo);
    }

    public void atualizarDados(String nome, String cidade, String endereco, String descricao, boolean ativo) {
        this.nome = Objects.requireNonNull(nome).strip();
        this.cidade = Objects.requireNonNull(cidade).strip();
        this.endereco = endereco == null ? "" : endereco.strip();
        this.descricao = descricao == null ? "" : descricao.strip();
        this.ativo = ativo;
    }

    public int vagasParaFotos() {
        return MAX_FOTOS - fotos.size();
    }

    /** Adiciona a foto no final da galeria. */
    public ClienteFoto adicionarFoto(String arquivo, String contentType) {
        if (vagasParaFotos() <= 0) {
            throw new RegraNegocioException("Limite de %d fotos por cliente atingido".formatted(MAX_FOTOS));
        }
        int proximaOrdem = fotos.stream().mapToInt(ClienteFoto::getOrdem).max().orElse(-1) + 1;
        ClienteFoto foto = new ClienteFoto(this, arquivo, contentType, proximaOrdem);
        fotos.add(foto);
        marcarAlterado();
        return foto;
    }

    /**
     * Remove a foto da galeria.
     *
     * @return o arquivo removido (para ser excluido do armazenamento)
     */
    public String removerFoto(Long fotoId) {
        ClienteFoto foto = buscarFoto(fotoId);
        fotos.remove(foto);
        marcarAlterado();
        return foto.getArquivo();
    }

    /** Coloca a foto como primeira da galeria. */
    public void definirCapa(Long fotoId) {
        ClienteFoto foto = buscarFoto(fotoId);
        int menorOrdem = fotos.stream().mapToInt(ClienteFoto::getOrdem).min().orElse(0);
        if (foto.getOrdem() > menorOrdem || fotosComOrdem(menorOrdem) > 1) {
            foto.alterarOrdem(menorOrdem - 1);
            marcarAlterado();
        }
    }

    public ClienteFoto buscarFoto(Long fotoId) {
        return fotos.stream()
                .filter(foto -> foto.getId().equals(fotoId))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto nao encontrada"));
    }

    /** Fotos na ordem de exibicao (a primeira e a capa). */
    public List<ClienteFoto> fotosOrdenadas() {
        List<ClienteFoto> ordenadas = new ArrayList<>(fotos);
        ordenadas.sort(ORDEM_DAS_FOTOS);
        return Collections.unmodifiableList(ordenadas);
    }

    public Optional<ClienteFoto> capa() {
        return fotos.stream().min(ORDEM_DAS_FOTOS);
    }

    public List<String> arquivosDasFotos() {
        return fotos.stream().map(ClienteFoto::getArquivo).toList();
    }

    private long fotosComOrdem(int ordem) {
        return fotos.stream().filter(foto -> foto.getOrdem() == ordem).count();
    }

    /** Alteracoes so nas fotos nao disparam o @PreUpdate do cliente. */
    private void marcarAlterado() {
        atualizadoEm = Instant.now();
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

    public String getCidade() {
        return cidade;
    }

    public String getEndereco() {
        return endereco;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
