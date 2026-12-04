package br.com.catalogo.produto;

import java.net.URI;
import java.time.Duration;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.com.catalogo.comum.PaginaResponse;
import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;
import br.com.catalogo.produto.ProdutoService.ImagemProduto;
import br.com.catalogo.produto.dto.FiltroProduto;
import br.com.catalogo.produto.dto.ProdutoRequest;
import br.com.catalogo.produto.dto.ProdutoResponse;
import br.com.catalogo.seguranca.Acesso;
import jakarta.validation.Valid;

/**
 * Endpoints REST do cadastro de produtos.
 * Leituras sao publicas (visitantes so veem itens ativos); alteracoes exigem login no painel (ver SegurancaConfig).
 */
@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {

    private final ProdutoService service;

    public ProdutoController(ProdutoService service) {
        this.service = service;
    }

    @GetMapping
    public PaginaResponse<ProdutoResponse> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) String categoria,
            @RequestParam(defaultValue = "false") boolean somenteAtivos,
            @PageableDefault(size = 20, sort = { "categoria", "nome" }, direction = Sort.Direction.ASC)
            Pageable pageable) {
        // Visitantes so enxergam produtos ativos; itens ocultos aparecem apenas para o painel.
        FiltroProduto filtro = new FiltroProduto(busca, categoria, somenteAtivos || !Acesso.ehAdmin());
        return PaginaResponse.de(service.listar(filtro, pageable));
    }

    @GetMapping("/categorias")
    public List<String> listarCategorias(@RequestParam(defaultValue = "false") boolean somenteAtivos) {
        return service.listarCategorias(somenteAtivos || !Acesso.ehAdmin());
    }

    @GetMapping("/{id}")
    public ProdutoResponse buscar(@PathVariable Long id) {
        ProdutoResponse produto = service.buscarPorId(id);
        if (!produto.ativo() && !Acesso.ehAdmin()) {
            throw new RecursoNaoEncontradoException("Produto %d nao encontrado".formatted(id));
        }
        return produto;
    }

    @PostMapping
    public ResponseEntity<ProdutoResponse> criar(@Valid @RequestBody ProdutoRequest request) {
        ProdutoResponse criado = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    public ProdutoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ProdutoRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping(path = "/{id}/imagem", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProdutoResponse enviarImagem(@PathVariable Long id, @RequestPart("arquivo") MultipartFile arquivo) {
        return service.atualizarImagem(id, arquivo);
    }

    @DeleteMapping("/{id}/imagem")
    public ResponseEntity<Void> removerImagem(@PathVariable Long id) {
        service.removerImagem(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/imagem")
    public ResponseEntity<Resource> baixarImagem(@PathVariable Long id) {
        ImagemProduto imagem = service.carregarImagem(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagem.contentType()))
                // A URL muda quando a foto e trocada (parametro "v"), entao pode ficar em cache.
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(imagem.recurso());
    }
}
