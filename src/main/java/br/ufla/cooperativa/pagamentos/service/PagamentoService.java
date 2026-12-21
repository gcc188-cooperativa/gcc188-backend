package br.ufla.cooperativa.pagamentos.service;

import br.ufla.cooperativa.contratos.service.ContratoService;
import br.ufla.cooperativa.pagamentos.persistence.Pagamento;
import br.ufla.cooperativa.pagamentos.persistence.PagamentoRepository;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.model.BaixaRequest;
import br.ufla.gcc188.cooperativa.api.model.ContratoStatus;
import br.ufla.gcc188.cooperativa.api.model.EstornoRequest;
import br.ufla.gcc188.cooperativa.api.model.PagamentoStatus;
import br.ufla.gcc188.cooperativa.api.model.RepasseRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PagamentoService {
    private static final List<String> VIA_COOPERADO = List.of("contrato", "cooperado", "id");
    private static final List<String> VIA_CLIENTE = List.of("contrato", "cliente", "id");

    private final PagamentoRepository repo;
    private final ContratoService contratos;
    private final TempoNegocio tempo;

    public PagamentoService(PagamentoRepository repo, ContratoService contratos, TempoNegocio tempo) {
        this.repo = repo;
        this.contratos = contratos;
        this.tempo = tempo;
    }

    private br.ufla.gcc188.cooperativa.api.model.Pagamento paraResponse(Pagamento p) {
        boolean atraso = p.getStatus() == PagamentoStatus.PREVISTO && p.getDataVencimento().isBefore(tempo.hoje());
        return new br.ufla.gcc188.cooperativa.api.model.Pagamento()
                .id(p.getId()).contratoId(p.getContrato().getId()).numeroParcela(p.getNumeroParcela())
                .dataVencimento(p.getDataVencimento()).valorBruto(p.getValorBruto()).valorTaxa(p.getValorTaxa())
                .valorLiquido(p.getValorLiquido()).status(p.getStatus()).emAtraso(atraso)
                .dataBaixa(p.getDataBaixa()).baixadoPorId(p.getBaixadoPorId()).dataRepasse(p.getDataRepasse())
                .repassadoPorId(p.getRepassadoPorId()).observacao(p.getObservacao()).versao(p.getVersao())
                .criadoEm(Modelos.dataHora(p.getCriadoEm())).atualizadoEm(Modelos.dataHora(p.getAtualizadoEm()));
    }

    @Transactional(readOnly = true)
    public Page<br.ufla.gcc188.cooperativa.api.model.Pagamento> listar(Long contratoId, PagamentoStatus status,
            LocalDate de, LocalDate ate, Boolean emAtraso, Ator ator, Pageable pg) {
        LocalDate hoje = tempo.hoje();
        List<Specification<Pagamento>> f = new ArrayList<>();
        f.add(EscopoDoUsuario.<Pagamento>de(ator, VIA_COOPERADO, VIA_CLIENTE));
        if (contratoId != null) f.add((root, q, cb) -> cb.equal(root.get("contrato").get("id"), contratoId));
        if (status != null) f.add((root, q, cb) -> cb.equal(root.get("status"), status));
        if (de != null) f.add((root, q, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("dataVencimento"), de));
        if (ate != null) f.add((root, q, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("dataVencimento"), ate));
        if (emAtraso != null) {
            f.add((root, q, cb) -> {
                var atrasado = cb.and(cb.equal(root.get("status"), PagamentoStatus.PREVISTO),
                        cb.lessThan(root.<LocalDate>get("dataVencimento"), hoje));
                return emAtraso ? atrasado : cb.not(atrasado);
            });
        }
        return repo.findAll(Specs.todos(f), pg).map(this::paraResponse);
    }

    @Transactional(readOnly = true)
    public br.ufla.gcc188.cooperativa.api.model.Pagamento buscar(Long id, Ator ator) {
        return paraResponse(carregar(id, ator));
    }

    /** RF-PAG-02: PREVISTO para PAGO; só contratos ATIVOS aceitam baixa (RN06). */
    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Pagamento baixar(Long id, BaixaRequest r, Ator ator) {
        Pagamento p = carregar(id, ator);
        if (p.getContrato().getStatus() != ContratoStatus.ATIVO)
            throw new ConflitoException("Somente contratos ATIVOS aceitam baixa (RN06)", null);
        if (p.getStatus() != PagamentoStatus.PREVISTO)
            throw new ConflitoException("Somente pagamentos PREVISTO aceitam baixa", null);
        p.setStatus(PagamentoStatus.PAGO);
        p.setDataBaixa(r.getDataBaixa());
        p.setBaixadoPorId(ator.id());
        p.setObservacao(Texto.validar(r.getObservacao(), "observacao"));
        repo.saveAndFlush(p);
        return paraResponse(p);
    }

    /** RF-PAG-03: PAGO para REPASSADO; o valor repassado é o líquido congelado (RN07). */
    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Pagamento repassar(Long id, RepasseRequest r, Ator ator) {
        Pagamento p = carregar(id, ator);
        if (p.getStatus() != PagamentoStatus.PAGO)
            throw new ConflitoException("O repasse só é permitido sobre pagamento PAGO (RN07)", null);
        if (r.getDataRepasse().isBefore(p.getDataBaixa()))
            throw new RegraNegocioException("RN07", "data_repasse", "O repasse não pode ser anterior à baixa");
        p.setStatus(PagamentoStatus.REPASSADO);
        p.setDataRepasse(r.getDataRepasse());
        p.setRepassadoPorId(ator.id());
        repo.saveAndFlush(p);
        return paraResponse(p);
    }

    /** RF-PAG-04: estorno de baixa ainda não repassada (PAGO para PREVISTO). */
    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Pagamento estornar(Long id, EstornoRequest r, Ator ator) {
        Pagamento p = carregar(id, ator);
        if (p.getStatus() != PagamentoStatus.PAGO)
            throw new ConflitoException("Somente baixas ainda não repassadas podem ser estornadas", null);
        p.setStatus(PagamentoStatus.PREVISTO);
        p.setDataBaixa(null);
        p.setBaixadoPorId(null);
        p.setObservacao(Texto.validar(r.getJustificativa(), "justificativa").trim());
        repo.saveAndFlush(p);
        return paraResponse(p);
    }

    private Pagamento carregar(Long id, Ator ator) {
        Specification<Pagamento> spec = Specs.todos(List.of(
                (Specification<Pagamento>) (root, q, cb) -> cb.equal(root.get("id"), id),
                EscopoDoUsuario.<Pagamento>de(ator, VIA_COOPERADO, VIA_CLIENTE)));
        return repo.findOne(spec).orElseThrow(() -> new NaoEncontradoException("Pagamento não encontrado"));
    }
}
