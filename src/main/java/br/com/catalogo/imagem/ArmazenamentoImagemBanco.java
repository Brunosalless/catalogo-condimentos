package br.com.catalogo.imagem;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;

/**
 * Grava as fotos no banco de dados (app.storage.tipo=banco). Indicado para hospedagens em que o disco
 * e apagado a cada reinicio: as fotos sobrevivem junto com os demais dados.
 */
@Service
@ConditionalOnProperty(name = "app.storage.tipo", havingValue = "banco")
public class ArmazenamentoImagemBanco implements ArmazenamentoImagem {

    private static final Logger log = LoggerFactory.getLogger(ArmazenamentoImagemBanco.class);

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transacaoPropria;

    public ArmazenamentoImagemBanco(JdbcTemplate jdbc, PlatformTransactionManager gerenciador) {
        this.jdbc = jdbc;
        // A exclusao roda depois do commit (ou rollback) da operacao principal, em transacao separada.
        this.transacaoPropria = new TransactionTemplate(gerenciador);
        this.transacaoPropria.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public ImagemArmazenada salvar(MultipartFile arquivo) {
        ArquivoValidado foto = ArquivoValidado.de(arquivo);
        jdbc.update("INSERT INTO arquivo_imagem (nome, content_type, conteudo) VALUES (?, ?, ?)",
                foto.nome(), foto.tipo().contentType(), foto.conteudo());
        return foto.comoImagemArmazenada();
    }

    @Override
    public Resource carregar(String arquivo) {
        List<byte[]> encontrados = jdbc.query("SELECT conteudo FROM arquivo_imagem WHERE nome = ?",
                (linha, numero) -> linha.getBytes(1), arquivo);
        if (encontrados.isEmpty()) {
            throw new RecursoNaoEncontradoException("Foto nao encontrada");
        }
        return new ByteArrayResource(encontrados.get(0));
    }

    @Override
    public void excluir(String arquivo) {
        if (arquivo == null) {
            return;
        }
        try {
            transacaoPropria.executeWithoutResult(
                    status -> jdbc.update("DELETE FROM arquivo_imagem WHERE nome = ?", arquivo));
        } catch (DataAccessException e) {
            // A exclusao da foto nao deve derrubar a operacao principal.
            log.warn("Nao foi possivel excluir a foto {}", arquivo, e);
        }
    }
}
