package br.ufla.cooperativa.pagamentos.service;

import br.ufla.cooperativa.contratos.service.PagamentosDoContrato;
import br.ufla.cooperativa.contratos.service.PendenciasFinanceiras;
import br.ufla.cooperativa.pagamentos.persistence.Pagamento;
import br.ufla.cooperativa.pagamentos.persistence.PagamentoRepository;
import br.ufla.cooperativa.shared.Modelos;
import br.ufla.gcc188.cooperativa.api.model.PagamentoStatus;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Implementa as portas declaradas em contratos, sem criar dependência de contratos para pagamentos. */
@Component
public class PagamentosAdapter implements PendenciasFinanceiras, PagamentosDoContrato {
    private final PagamentoRepository repo;

    public PagamentosAdapter(PagamentoRepository repo) {
        this.repo = repo;
    }

    private static br.ufla.gcc188.cooperativa.api.model.Pagamento paraModelo(Pagamento p) {
        return new br.ufla.gcc188.cooperativa.api.model.Pagamento()
                .id(p.getId()).contratoId(p.getContrato().getId()).numeroParcela(p.getNumeroParcela())
                .dataVencimento(p.getDataVencimento()).valorBruto(p.getValorBruto()).valorTaxa(p.getValorTaxa())
                .valorLiquido(p.getValorLiquido()).status(p.getStatus()).dataBaixa(p.getDataBaixa())
                .baixadoPorId(p.getBaixadoPorId()).dataRepasse(p.getDataRepasse())
                .repassadoPorId(p.getRepassadoPorId()).observacao(p.getObservacao()).versao(p.getVersao())
                .criadoEm(Modelos.dataHora(p.getCriadoEm())).atualizadoEm(Modelos.dataHora(p.getAtualizadoEm()));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean temPendencias(Long contratoId) {
        return repo.existsByContratoIdAndStatusIn(contratoId, List.of(PagamentoStatus.PREVISTO, PagamentoStatus.PAGO));
    }

    @Override
    @Transactional(readOnly = true)
    public List<br.ufla.gcc188.cooperativa.api.model.Pagamento> listar(Long contratoId) {
        return repo.findByContratoIdOrderByNumeroParcela(contratoId).stream().map(PagamentosAdapter::paraModelo).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<br.ufla.gcc188.cooperativa.api.model.Pagamento> listarPaginado(Long contratoId, Pageable pageable) {
        return repo.findByContratoId(contratoId, pageable).map(PagamentosAdapter::paraModelo);
    }
}
