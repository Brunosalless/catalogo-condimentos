package br.com.catalogo.produto;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;
import br.com.catalogo.imagem.ArmazenamentoImagem;
import br.com.catalogo.imagem.ArquivosTransacionais;
import br.com.catalogo.imagem.ImagemArmazenada;
import br.com.catalogo.produto.dto.FiltroProduto;
import br.com.catalogo.produto.dto.ProdutoRequest;
import br.com.catalogo.produto.dto.ProdutoResponse;

/**
 * Regras de negocio do cadastro de produtos.
 */
@Service
@Transactional(readOnly = true)
public class ProdutoService {

    private final ProdutoRepository repository;
    private final ArmazenamentoImagem armazenamento;
    private final ArquivosTransacionais arquivos;

    public ProdutoService(ProdutoRepository repository, ArmazenamentoImagem armazenamento,
            ArquivosTransacionais arquivos) {
        this.repository = repository;
        this.armazenamento = armazenamento;
        this.arquivos = arquivos;
    }

    public Page<ProdutoResponse> listar(FiltroProduto filtro, Pageable pageable) {
        return repository.findAll(ProdutoSpecifications.comFiltro(filtro), pageable).map(ProdutoResponse::de);
    }

    public List<String> listarCategorias(boolean somenteAtivos) {
        return repository.listarCategorias(somenteAtivos);
    }

    public ProdutoResponse buscarPorId(Long id) {
        return ProdutoResponse.de(buscarEntidade(id));
    }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest request) {
        Produto produto = new Produto(request.nome(), request.descricao(), request.categoria(),
                request.preco(), request.unidade(), request.ativoOuPadrao(), unidadesPorPacote(request));
        return ProdutoResponse.de(repository.save(produto));
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest request) {
        Produto produto = buscarEntidade(id);
        produto.atualizarDados(request.nome(), request.descricao(), request.categoria(),
                request.preco(), request.unidade(), request.ativoOuPadrao(), unidadesPorPacote(request));
        return ProdutoResponse.de(repository.saveAndFlush(produto));
    }

    @Transactional
    public void excluir(Long id) {
        Produto produto = buscarEntidade(id);
        repository.delete(produto);
        arquivos.excluirAposCommit(produto.getImagemArquivo());
    }

    @Transactional
    public ProdutoResponse atualizarImagem(Long id, MultipartFile arquivo) {
        Produto produto = buscarEntidade(id);
        ImagemArmazenada nova = armazenamento.salvar(arquivo);
        arquivos.excluirSeFalhar(nova.arquivo());

        String anterior = produto.definirImagem(nova.arquivo(), nova.contentType());
        arquivos.excluirAposCommit(anterior);
        return ProdutoResponse.de(repository.saveAndFlush(produto));
    }

    @Transactional
    public void removerImagem(Long id) {
        Produto produto = buscarEntidade(id);
        arquivos.excluirAposCommit(produto.removerImagem());
    }

    public ImagemProduto carregarImagem(Long id) {
        Produto produto = buscarEntidade(id);
        if (!produto.possuiImagem()) {
            throw new RecursoNaoEncontradoException("Produto sem foto");
        }
        Resource recurso = armazenamento.carregar(produto.getImagemArquivo());
        return new ImagemProduto(recurso, produto.getImagemContentType());
    }

    /** Usa o valor informado ou, se vazio, a regra de pacotes pela embalagem. */
    private static int unidadesPorPacote(ProdutoRequest request) {
        return request.unidadesPorPacote() != null
                ? request.unidadesPorPacote()
                : RegraDePacote.sugerirUnidadesPorPacote(request.nome(), request.unidade());
    }

    private Produto buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto %d nao encontrado".formatted(id)));
    }

    public record ImagemProduto(Resource recurso, String contentType) {
    }
}
