package br.ufla.cooperativa.contratos.web;

import br.ufla.cooperativa.contratos.service.ContratoService;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.ContratosApi;
import br.ufla.gcc188.cooperativa.api.model.Contrato;
import br.ufla.gcc188.cooperativa.api.model.ContratoAtualizacao;
import br.ufla.gcc188.cooperativa.api.model.ContratoDetalhe;
import br.ufla.gcc188.cooperativa.api.model.ContratoEntrada;
import br.ufla.gcc188.cooperativa.api.model.ContratoPagina;
import br.ufla.gcc188.cooperativa.api.model.ContratoStatus;
import br.ufla.gcc188.cooperativa.api.model.Pagamento;
import br.ufla.gcc188.cooperativa.api.model.PagamentoPagina;
import br.ufla.gcc188.cooperativa.api.model.ReprovacaoRequest;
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
public class ContratoController implements ContratosApi {
    private static final Map<String, String> ORDENAVEIS = Map.of("id", "id", "data_inicio", "dataInicio",
            "valor_total", "valorTotal", "status", "status", "criado_em", "criadoEm");
    private static final Map<String, String> ORDENAVEIS_PAGAMENTOS = Map.of("numero_parcela", "numeroParcela",
            "data_vencimento", "dataVencimento");
    private final ContratoService service;

    public ContratoController(ContratoService service) {
        this.service = service;
    }

    private static ContratoPagina pagina(Page<Contrato> p) {
        return new ContratoPagina().content(p.getContent()).page(p.getNumber()).size(p.getSize())
                .totalElements(p.getTotalElements()).totalPages(p.getTotalPages());
    }

    private static PagamentoPagina paginaPagamentos(Page<Pagamento> p) {
        return new PagamentoPagina().content(p.getContent()).page(p.getNumber()).size(p.getSize())
                .totalElements(p.getTotalElements()).totalPages(p.getTotalPages());
    }

    @Override
    @PreAuthorize("hasAnyRole('MOTORISTA','ADMINISTRADOR')")
    public ResponseEntity<Contrato> criarContrato(ContratoEntrada r) {
        Contrato c = service.criar(r, Ator.atual());
        return ResponseEntity.created(URI.create("/api/v1/contratos/" + c.getId())).body(c);
    }

    @Override
    public ResponseEntity<ContratoPagina> listarContratos(ContratoStatus status, Long cooperadoId, Long clienteId,
            LocalDate dataInicioDe, LocalDate dataInicioAte, Integer page, Integer size, String sort) {
        var pg = Paginacao.de(page == null ? 0 : page, size == null ? 20 : size, sort, ORDENAVEIS,
                Sort.by(Sort.Direction.DESC, "id"));
        return ResponseEntity.ok(pagina(service.listar(status, cooperadoId, clienteId, dataInicioDe, dataInicioAte,
                Ator.atual(), pg)));
    }

    @Override
    public ResponseEntity<ContratoDetalhe> obterContrato(Long id) {
        return ResponseEntity.ok(service.detalhar(id, Ator.atual()));
    }

    @Override
    public ResponseEntity<PagamentoPagina> listarPagamentosDoContrato(Long id, Integer page, Integer size,
            String sort) {
        var pg = Paginacao.de(page == null ? 0 : page, size == null ? 20 : size, sort, ORDENAVEIS_PAGAMENTOS,
                Sort.by("numeroParcela").and(Sort.by("id")));
        return ResponseEntity.ok(paginaPagamentos(service.listarPagamentos(id, Ator.atual(), pg)));
    }

    @Override
    @PreAuthorize("hasAnyRole('MOTORISTA','ADMINISTRADOR')")
    public ResponseEntity<Contrato> atualizarContrato(Long id, ContratoAtualizacao r) {
        return ResponseEntity.ok(service.atualizar(id, r, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasAnyRole('MOTORISTA','ADMINISTRADOR')")
    public ResponseEntity<Void> excluirContrato(Long id) {
        service.excluir(id, Ator.atual());
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasAnyRole('MOTORISTA','ADMINISTRADOR')")
    public ResponseEntity<Contrato> submeterContrato(Long id) {
        return ResponseEntity.ok(service.submeter(id, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Contrato> aprovarContrato(Long id) {
        return ResponseEntity.ok(service.aprovar(id, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Contrato> reprovarContrato(Long id, ReprovacaoRequest r) {
        return ResponseEntity.ok(service.reprovar(id, r.getMotivo(), Ator.atual()));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Contrato> encerrarContrato(Long id) {
        return ResponseEntity.ok(service.encerrar(id, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Contrato> cancelarContrato(Long id) {
        return ResponseEntity.ok(service.cancelar(id, Ator.atual()));
    }
}
