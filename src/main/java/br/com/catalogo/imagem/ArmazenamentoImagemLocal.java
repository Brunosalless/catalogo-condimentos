package br.com.catalogo.imagem;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import br.com.catalogo.comum.excecao.ImagemInvalidaException;
import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;
import br.com.catalogo.config.AppProperties;

/**
 * Grava as fotos em uma pasta do disco (configurada em app.storage.diretorio).
 */
@Service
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
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ImagemInvalidaException("Nenhuma foto foi enviada");
        }
        try {
            byte[] conteudo = arquivo.getBytes();
            TipoImagem tipo = TipoImagem.detectar(conteudo)
                    .orElseThrow(() -> new ImagemInvalidaException("Formato invalido. Use JPG, PNG ou WEBP"));

            // Nome aleatorio: evita colisao e nunca usa o nome enviado pelo usuario.
            String nome = UUID.randomUUID() + tipo.extensao();
            Files.write(diretorio.resolve(nome), conteudo);
            return new ImagemArmazenada(nome, tipo.contentType());
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar a foto", e);
        }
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
