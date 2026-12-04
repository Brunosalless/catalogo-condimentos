package br.com.catalogo.cliente;

import java.net.URI;
import java.time.Duration;
import java.util.List;

import org.springframework.core.io.Resource;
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

import br.com.catalogo.cliente.ClienteService.FotoCliente;
import br.com.catalogo.cliente.dto.ClienteRequest;
import br.com.catalogo.cliente.dto.ClienteResponse;
import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;
import br.com.catalogo.seguranca.Acesso;
import jakarta.validation.Valid;

/**
 * Endpoints REST dos clientes (mercados) e suas fotos.
 * Leituras sao publicas (visitantes so veem itens ativos); alteracoes exigem login no painel (ver SegurancaConfig).
 */
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @GetMapping
    public List<ClienteResponse> listar(@RequestParam(defaultValue = "false") boolean somenteAtivos) {
        // Visitantes so enxergam clientes visiveis; os ocultos aparecem apenas para o painel.
        return service.listar(somenteAtivos || !Acesso.ehAdmin());
    }

    @GetMapping("/{id}")
    public ClienteResponse buscar(@PathVariable Long id) {
        ClienteResponse cliente = service.buscarPorId(id);
        if (!cliente.ativo() && !Acesso.ehAdmin()) {
            throw new RecursoNaoEncontradoException("Cliente %d nao encontrado".formatted(id));
        }
        return cliente;
    }

    @PostMapping
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody ClienteRequest request) {
        ClienteResponse criado = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    public ClienteResponse atualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/{id}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ClienteResponse adicionarFotos(@PathVariable Long id,
            @RequestPart("arquivos") List<MultipartFile> arquivos) {
        return service.adicionarFotos(id, arquivos);
    }

    @DeleteMapping("/{id}/fotos/{fotoId}")
    public ResponseEntity<Void> removerFoto(@PathVariable Long id, @PathVariable Long fotoId) {
        service.removerFoto(id, fotoId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/fotos/{fotoId}/capa")
    public ClienteResponse definirCapa(@PathVariable Long id, @PathVariable Long fotoId) {
        return service.definirCapa(id, fotoId);
    }

    @GetMapping("/{id}/fotos/{fotoId}")
    public ResponseEntity<Resource> baixarFoto(@PathVariable Long id, @PathVariable Long fotoId) {
        FotoCliente foto = service.carregarFoto(id, fotoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(foto.recurso());
    }
}
