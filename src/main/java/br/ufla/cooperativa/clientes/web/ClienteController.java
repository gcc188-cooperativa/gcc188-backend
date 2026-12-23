package br.ufla.cooperativa.clientes.web;

import br.ufla.cooperativa.clientes.service.ClienteService;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.ClientesApi;
import br.ufla.gcc188.cooperativa.api.model.Cliente;
import br.ufla.gcc188.cooperativa.api.model.ClienteConsulta;
import br.ufla.gcc188.cooperativa.api.model.ClienteCriacao;
import br.ufla.gcc188.cooperativa.api.model.ClienteDados;
import br.ufla.gcc188.cooperativa.api.model.ClientePagina;
import br.ufla.gcc188.cooperativa.api.model.SituacaoRequest;
import java.net.URI;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ClienteController implements ClientesApi {
    private static final Map<String, String> ORDENAVEIS = Map.of("id", "id", "nome", "nome", "documento", "documento");
    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    private static ClientePagina pagina(Page<ClienteConsulta> p) {
        return new ClientePagina().content(p.getContent()).page(p.getNumber()).size(p.getSize())
                .totalElements(p.getTotalElements()).totalPages(p.getTotalPages());
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Cliente> criarCliente(ClienteCriacao r) {
        Cliente c = service.cadastrar(r);
        return ResponseEntity.created(URI.create("/api/v1/clientes/" + c.getId())).body(c);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','FINANCEIRO','MOTORISTA')")
    public ResponseEntity<ClientePagina> listarClientes(String nome, String documento, Boolean ativo, Integer page,
            Integer size, String sort) {
        var pg = Paginacao.de(page == null ? 0 : page, size == null ? 20 : size, sort, ORDENAVEIS,
                Sort.by("nome").and(Sort.by("id")));
        return ResponseEntity.ok(pagina(service.listar(nome, documento, ativo, Ator.atual(), pg)));
    }

    @Override
    public ResponseEntity<ClienteConsulta> obterCliente(Long id) {
        return ResponseEntity.ok(service.buscar(id, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Cliente> atualizarCliente(Long id, ClienteDados r) {
        return ResponseEntity.ok(service.atualizar(id, r));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Cliente> alterarSituacaoCliente(Long id, SituacaoRequest r) {
        return ResponseEntity.ok(service.alterarSituacao(id, r.getAtivo()));
    }
}
