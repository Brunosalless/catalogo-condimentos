package br.com.catalogo.imagem;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Abstracao do local onde as fotos ficam. Hoje grava em disco
 * ({@link ArmazenamentoImagemLocal}); no futuro pode ser trocado por S3, por exemplo,
 * sem alterar o restante do sistema.
 */
public interface ArmazenamentoImagem {

    ImagemArmazenada salvar(MultipartFile arquivo);

    Resource carregar(String arquivo);

    void excluir(String arquivo);
}
