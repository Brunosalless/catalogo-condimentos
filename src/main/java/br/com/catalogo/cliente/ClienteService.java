package br.com.catalogo.cliente;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import br.com.catalogo.cliente.dto.ClienteRequest;
import br.com.catalogo.cliente.dto.ClienteResponse;
import br.com.catalogo.comum.excecao.ImagemInvalidaException;
import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;
import br.com.catalogo.comum.excecao.RegraNegocioException;
import br.com.catalogo.imagem.ArmazenamentoImagem;
import br.com.catalogo.imagem.ArquivosTransacionais;
import br.com.catalogo.imagem.ImagemArmazenada;

/**
 * Regras de negocio do cadastro de clientes (mercados) e de suas fotos.
 */
@Service
@Transactional(readOnly = true)
public class ClienteService {

    private final ClienteRepository repository;
    private final ArmazenamentoImagem armazenamento;
    private final ArquivosTransacionais arquivos;

    public ClienteService(ClienteRepository repository, ArmazenamentoImagem armazenamento,
            ArquivosTransacionais arquivos) {
        this.repository = repository;
        this.armazenamento = armazenamento;
        this.arquivos = arquivos;
    }

    public List<ClienteResponse> listar(boolean somenteAtivos) {
        List<Cliente> clientes = somenteAtivos
                ? repository.findByAtivoTrueOrderByNomeAsc()
                : repository.findAllByOrderByNomeAsc();
        return clientes.stream().map(ClienteResponse::de).toList();
    }

    public ClienteResponse buscarPorId(Long id) {
        return ClienteResponse.de(buscarEntidade(id));
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest request) {
        Cliente cliente = new Cliente(request.nome(), request.cidade(), request.endereco(),
                request.descricao(), request.ativoOuPadrao());
        return ClienteResponse.de(repository.save(cliente));
    }

    @Transactional
    public ClienteResponse atualizar(Long id, ClienteRequest request) {
        Cliente cliente = buscarEntidade(id);
        cliente.atualizarDados(request.nome(), request.cidade(), request.endereco(),
                request.descricao(), request.ativoOuPadrao());
        return ClienteResponse.de(repository.saveAndFlush(cliente));
    }

    @Transactional
    public void excluir(Long id) {
        Cliente cliente = buscarEntidade(id);
        List<String> arquivosDasFotos = cliente.arquivosDasFotos();
        repository.delete(cliente);
        arquivosDasFotos.forEach(arquivos::excluirAposCommit);
    }

    @Transactional
    public ClienteResponse adicionarFotos(Long id, List<MultipartFile> novasFotos) {
        List<MultipartFile> validas = novasFotos == null ? List.of()
                : novasFotos.stream().filter(foto -> !foto.isEmpty()).toList();
        if (validas.isEmpty()) {
            throw new ImagemInvalidaException("Nenhuma foto foi enviada");
        }

        Cliente cliente = buscarEntidade(id);
        // Confere o limite antes de gravar qualquer arquivo.
        if (validas.size() > cliente.vagasParaFotos()) {
            throw new RegraNegocioException("Cada cliente pode ter no maximo %d fotos (restam %d)"
                    .formatted(Cliente.MAX_FOTOS, cliente.vagasParaFotos()));
        }

        for (MultipartFile arquivo : validas) {
            ImagemArmazenada imagem = armazenamento.salvar(arquivo);
            arquivos.excluirSeFalhar(imagem.arquivo());
            cliente.adicionarFoto(imagem.arquivo(), imagem.contentType());
        }
        return ClienteResponse.de(repository.saveAndFlush(cliente));
    }

    @Transactional
    public void removerFoto(Long id, Long fotoId) {
        Cliente cliente = buscarEntidade(id);
        arquivos.excluirAposCommit(cliente.removerFoto(fotoId));
    }

    @Transactional
    public ClienteResponse definirCapa(Long id, Long fotoId) {
        Cliente cliente = buscarEntidade(id);
        cliente.definirCapa(fotoId);
        return ClienteResponse.de(repository.saveAndFlush(cliente));
    }

    public FotoCliente carregarFoto(Long id, Long fotoId) {
        ClienteFoto foto = buscarEntidade(id).buscarFoto(fotoId);
        return new FotoCliente(armazenamento.carregar(foto.getArquivo()), foto.getContentType());
    }

    private Cliente buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente %d nao encontrado".formatted(id)));
    }

    public record FotoCliente(Resource recurso, String contentType) {
    }
}
