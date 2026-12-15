package br.ufla.cooperativa.cooperados.web;

import br.ufla.cooperativa.cooperados.service.CooperadoService;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.CooperadosApi;
import br.ufla.gcc188.cooperativa.api.model.Cooperado;
import br.ufla.gcc188.cooperativa.api.model.CooperadoCriacao;
import br.ufla.gcc188.cooperativa.api.model.CooperadoDados;
import br.ufla.gcc188.cooperativa.api.model.CooperadoPagina;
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
public class CooperadoController implements CooperadosApi {
    private static final Map<String, String> ORDENAVEIS =
            Map.of("id", "id", "nome", "nome", "matricula", "matricula", "data_ingresso", "dataIngresso");
    private final CooperadoService service;

    public CooperadoController(CooperadoService service) {
        this.service = service;
    }

    private static CooperadoPagina pagina(Page<Cooperado> p) {
        return new CooperadoPagina().content(p.getContent()).page(p.getNumber()).size(p.getSize())
                .totalElements(p.getTotalElements()).totalPages(p.getTotalPages());
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Cooperado> criarCooperado(CooperadoCriacao r) {
        Cooperado c = service.cadastrar(r);
        return ResponseEntity.created(URI.create("/api/v1/cooperados/" + c.getId())).body(c);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','FINANCEIRO')")
    public ResponseEntity<CooperadoPagina> listarCooperados(String nome, String matricula, Boolean ativo, Integer page,
            Integer size, String sort) {
        var pg = Paginacao.de(page == null ? 0 : page, size == null ? 20 : size, sort, ORDENAVEIS,
                Sort.by("nome").and(Sort.by("id")));
        return ResponseEntity.ok(pagina(service.listar(nome, matricula, ativo, pg)));
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','FINANCEIRO','MOTORISTA')")
    public ResponseEntity<Cooperado> obterCooperado(Long id) {
        return ResponseEntity.ok(service.buscar(id, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Cooperado> atualizarCooperado(Long id, CooperadoDados r) {
        return ResponseEntity.ok(service.atualizar(id, r));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Cooperado> alterarSituacaoCooperado(Long id, SituacaoRequest r) {
        return ResponseEntity.ok(service.alterarSituacao(id, r.getAtivo()));
    }
}
