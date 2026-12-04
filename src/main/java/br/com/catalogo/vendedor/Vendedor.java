package br.com.catalogo.vendedor;

import java.util.Objects;

import br.com.catalogo.comum.excecao.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Vendedor que recebe pedidos pelo WhatsApp. O cliente escolhe para quem enviar.
 */
@Entity
@Table(name = "vendedor")
public class Vendedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nome;

    /** Somente digitos, com o codigo do pais (ex.: 5562999999999). */
    @Column(nullable = false, length = 15, unique = true)
    private String whatsapp;

    @Column(nullable = false)
    private boolean ativo;

    /** Exigido pelo JPA. */
    protected Vendedor() {
    }

    public Vendedor(String nome, String whatsapp, boolean ativo) {
        atualizarDados(nome, whatsapp, ativo);
    }

    public void atualizarDados(String nome, String whatsapp, boolean ativo) {
        this.nome = Objects.requireNonNull(nome).strip();
        this.whatsapp = normalizarWhatsapp(whatsapp);
        this.ativo = ativo;
    }

    /**
     * Aceita "(62) 99999-9999", "+55 62 99999-9999" etc. Numeros so com DDD (10 ou 11 digitos)
     * recebem o 55 do Brasil na frente.
     */
    public static String normalizarWhatsapp(String informado) {
        String digitos = informado == null ? "" : informado.replaceAll("\\D", "");
        if (digitos.length() == 10 || digitos.length() == 11) {
            digitos = "55" + digitos;
        }
        if (digitos.length() < 12 || digitos.length() > 15) {
            throw new RegraNegocioException("WhatsApp invalido. Informe o DDD e o numero.");
        }
        return digitos;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getWhatsapp() {
        return whatsapp;
    }

    public boolean isAtivo() {
        return ativo;
    }
}
