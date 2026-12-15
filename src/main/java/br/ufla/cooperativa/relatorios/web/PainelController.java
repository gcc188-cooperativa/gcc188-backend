package br.ufla.cooperativa.relatorios.web;

import br.ufla.cooperativa.relatorios.service.RelatorioService;
import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.PainelApi;
import br.ufla.gcc188.cooperativa.api.model.Indicadores;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PainelController implements PainelApi {
    private final RelatorioService service;

    public PainelController(RelatorioService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<Indicadores> obterIndicadores() {
        return ResponseEntity.ok(service.painel(Ator.atual()));
    }
}
