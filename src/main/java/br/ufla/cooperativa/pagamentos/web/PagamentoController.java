package br.ufla.cooperativa.pagamentos.web;

import br.ufla.cooperativa.pagamentos.service.PagamentoService;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.PagamentosApi;
import br.ufla.gcc188.cooperativa.api.model.BaixaRequest;
import br.ufla.gcc188.cooperativa.api.model.EstornoRequest;
import br.ufla.gcc188.cooperativa.api.model.Pagamento;
import br.ufla.gcc188.cooperativa.api.model.PagamentoPagina;
import br.ufla.gcc188.cooperativa.api.model.PagamentoStatus;
import br.ufla.gcc188.cooperativa.api.model.RepasseRequest;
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
public class PagamentoController implements PagamentosApi {
    private static final Map<String, String> ORDENAVEIS = Map.of("id", "id", "data_vencimento", "dataVencimento",
            "status", "status", "valor_bruto", "valorBruto", "numero_parcela", "numeroParcela");
    private final PagamentoService service;

    public PagamentoController(PagamentoService service) {
        this.service = service;
    }

    private static PagamentoPagina pagina(Page<Pagamento> p) {
        return new PagamentoPagina().content(p.getContent()).page(p.getNumber()).size(p.getSize())
                .totalElements(p.getTotalElements()).totalPages(p.getTotalPages());
    }

    @Override
    public ResponseEntity<PagamentoPagina> listarPagamentos(Long contratoId, PagamentoStatus status,
            LocalDate vencimentoDe, LocalDate vencimentoAte, Boolean emAtraso, Integer page, Integer size,
            String sort) {
        var pg = Paginacao.de(page == null ? 0 : page, size == null ? 20 : size, sort, ORDENAVEIS,
                Sort.by("dataVencimento").and(Sort.by("id")));
        return ResponseEntity.ok(pagina(service.listar(contratoId, status, vencimentoDe, vencimentoAte, emAtraso,
                Ator.atual(), pg)));
    }

    @Override
    public ResponseEntity<Pagamento> obterPagamento(Long id) {
        return ResponseEntity.ok(service.buscar(id, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasRole('FINANCEIRO')")
    public ResponseEntity<Pagamento> registrarBaixa(Long id, BaixaRequest r) {
        return ResponseEntity.ok(service.baixar(id, r, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasRole('FINANCEIRO')")
    public ResponseEntity<Pagamento> registrarRepasse(Long id, RepasseRequest r) {
        return ResponseEntity.ok(service.repassar(id, r, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','FINANCEIRO')")
    public ResponseEntity<Pagamento> estornarBaixa(Long id, EstornoRequest r) {
        return ResponseEntity.ok(service.estornar(id, r, Ator.atual()));
    }
}
