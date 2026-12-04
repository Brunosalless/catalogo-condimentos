package br.com.catalogo.imagem;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;
import br.com.catalogo.config.AppProperties;

/**
 * Grava as fotos em uma pasta do disco (configurada em app.storage.diretorio). E o padrao.
 */
@Service
@ConditionalOnProperty(name = "app.storage.tipo", havingValue = "disco", matchIfMissing = true)
public class ArmazenamentoImagemLocal implements ArmazenamentoImagem {

    private static final Logger log = LoggerFactory.getLogger(ArmazenamentoImagemLocal.class);

    private final Path diretorio;

    public ArmazenamentoImagemLocal(AppProperties properties) {
        this.diretorio = Path.of(properties.storage().diretorio()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(diretorio);
        } catch (IOException e) {
            throw new UncheckedIOException("Nao foi possivel criar a pasta de imagens: " + diretorio, e);
        }
    }

    @Override
    public ImagemArmazenada salvar(MultipartFile arquivo) {
        ArquivoValidado foto = ArquivoValidado.de(arquivo);
        try {
            Files.write(diretorio.resolve(foto.nome()), foto.conteudo());
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar a foto", e);
        }
        return foto.comoImagemArmazenada();
    }

    @Override
    public Resource carregar(String arquivo) {
        Path caminho = resolver(arquivo);
        if (!Files.isRegularFile(caminho)) {
            throw new RecursoNaoEncontradoException("Foto nao encontrada");
        }
        return new FileSystemResource(caminho);
    }

    @Override
    public void excluir(String arquivo) {
        if (arquivo == null) {
            return;
        }
        try {
            Files.deleteIfExists(resolver(arquivo));
        } catch (IOException e) {
            // A exclusao da foto nao deve derrubar a operacao principal.
            log.warn("Nao foi possivel excluir a foto {}", arquivo, e);
        }
    }

    /** Impede acesso a arquivos fora da pasta de imagens (path traversal). */
    private Path resolver(String arquivo) {
        Path caminho = diretorio.resolve(arquivo).normalize();
        if (!caminho.startsWith(diretorio)) {
            throw new RecursoNaoEncontradoException("Foto nao encontrada");
        }
        return caminho;
    }
}
