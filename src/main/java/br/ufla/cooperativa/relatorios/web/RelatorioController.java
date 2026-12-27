package br.ufla.cooperativa.relatorios.web;

import br.ufla.cooperativa.relatorios.service.RelatorioService;
import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.RelatoriosApi;
import br.ufla.gcc188.cooperativa.api.model.Extrato;
import br.ufla.gcc188.cooperativa.api.model.Inadimplencia;
import br.ufla.gcc188.cooperativa.api.model.ResumoFinanceiro;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class RelatorioController implements RelatoriosApi {
    private final RelatorioService service;

    public RelatorioController(RelatorioService service) {
        this.service = service;
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','FINANCEIRO','MOTORISTA')")
    public ResponseEntity<Extrato> obterExtratoCooperado(Long id, LocalDate dataInicio, LocalDate dataFim) {
        return ResponseEntity.ok(service.extrato(id, dataInicio, dataFim, Ator.atual()));
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','FINANCEIRO')")
    public ResponseEntity<ResumoFinanceiro> obterResumoFinanceiro(LocalDate dataInicio, LocalDate dataFim) {
        return ResponseEntity.ok(service.resumo(dataInicio, dataFim));
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','FINANCEIRO')")
    public ResponseEntity<Inadimplencia> obterInadimplencia(LocalDate dataInicio, LocalDate dataFim) {
        return ResponseEntity.ok(service.inadimplencia(dataInicio, dataFim));
    }
}
