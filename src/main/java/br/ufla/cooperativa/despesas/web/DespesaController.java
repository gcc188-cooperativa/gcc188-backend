package br.ufla.cooperativa.despesas.web;

import br.ufla.cooperativa.despesas.service.DespesaService;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.DespesasApi;
import br.ufla.gcc188.cooperativa.api.model.Categoria;
import br.ufla.gcc188.cooperativa.api.model.Despesa;
import br.ufla.gcc188.cooperativa.api.model.DespesaAtualizacao;
import br.ufla.gcc188.cooperativa.api.model.DespesaEntrada;
import br.ufla.gcc188.cooperativa.api.model.DespesaPagina;
import br.ufla.gcc188.cooperativa.api.model.DespesaTotais;
import br.ufla.gcc188.cooperativa.api.model.Origem;
import java.net.URI;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','FINANCEIRO','MOTORISTA')")
public class DespesaController implements DespesasApi {
    private static final Map<String, String> ORDENAVEIS = Map.of("id", "id", "data_despesa", "dataDespesa",
            "valor", "valor", "categoria", "categoria");
    private final DespesaService service;

    public DespesaController(DespesaService service) {
        this.service = service;
    }

    private static DespesaPagina pagina(Page<Despesa> p) {
        return new DespesaPagina().content(p.getContent()).page(p.getNumber()).size(p.getSize())
                .totalElements(p.getTotalElements()).totalPages(p.getTotalPages());
    }

    @Override
    public ResponseEntity<Despesa> registrarDespesa(DespesaEntrada r) {
        Despesa d = service.registrar(r, Ator.atual());
        return ResponseEntity.created(URI.create("/api/v1/despesas/" + d.getId())).body(d);
    }

    @Override
    public ResponseEntity<DespesaPagina> listarDespesas(Origem origem, Categoria categoria, Long cooperadoId,
            LocalDate dataDe, LocalDate dataAte, Integer page, Integer size, String sort) {
        var pg = Paginacao.de(page == null ? 0 : page, size == null ? 20 : size, sort, ORDENAVEIS,
                Sort.by(Sort.Direction.DESC, "dataDespesa").and(Sort.by("id")));
        return ResponseEntity.ok(pagina(service.listar(origem, categoria, cooperadoId, dataDe, dataAte, Ator.atual(), pg)));
    }

    @Override
    public ResponseEntity<DespesaTotais> totalizarDespesas(Origem origem, Categoria categoria, Long cooperadoId,
            LocalDate dataDe, LocalDate dataAte) {
        return ResponseEntity.ok(service.totais(origem, categoria, cooperadoId, dataDe, dataAte, Ator.atual()));
    }

    @Override
    public ResponseEntity<Despesa> obterDespesa(Long id) {
        return ResponseEntity.ok(service.buscar(id, Ator.atual()));
    }

    @Override
    public ResponseEntity<Despesa> atualizarDespesa(Long id, DespesaAtualizacao r) {
        return ResponseEntity.ok(service.atualizar(id, r, Ator.atual()));
    }

    @Override
    public ResponseEntity<Void> excluirDespesa(Long id) {
        service.excluir(id, Ator.atual());
        return ResponseEntity.noContent().build();
    }
}
