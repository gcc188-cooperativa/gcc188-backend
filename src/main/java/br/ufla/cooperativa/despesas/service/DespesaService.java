package br.ufla.cooperativa.despesas.service;

import br.ufla.cooperativa.contratos.persistence.Contrato;
import br.ufla.cooperativa.contratos.persistence.ContratoRepository;
import br.ufla.cooperativa.cooperados.persistence.Cooperado;
import br.ufla.cooperativa.cooperados.persistence.CooperadoRepository;
import br.ufla.cooperativa.despesas.persistence.Despesa;
import br.ufla.cooperativa.despesas.persistence.DespesaRepository;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.model.Categoria;
import br.ufla.gcc188.cooperativa.api.model.DespesaAtualizacao;
import br.ufla.gcc188.cooperativa.api.model.DespesaEntrada;
import br.ufla.gcc188.cooperativa.api.model.DespesaTotais;
import br.ufla.gcc188.cooperativa.api.model.Origem;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import br.ufla.gcc188.cooperativa.api.model.TotalPorCategoria;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DespesaService {
    private static final List<String> VIA_COOPERADO = List.of("cooperado", "id");

    private final DespesaRepository repo;
    private final CooperadoRepository cooperados;
    private final ContratoRepository contratos;

    public DespesaService(DespesaRepository repo, CooperadoRepository cooperados, ContratoRepository contratos) {
        this.repo = repo;
        this.cooperados = cooperados;
        this.contratos = contratos;
    }

    public static br.ufla.gcc188.cooperativa.api.model.Despesa paraResponse(Despesa d) {
        return new br.ufla.gcc188.cooperativa.api.model.Despesa()
                .id(d.getId()).origem(d.getOrigem()).categoria(d.getCategoria()).descricao(d.getDescricao())
                .valor(d.getValor()).dataDespesa(d.getDataDespesa())
                .cooperadoId(d.getCooperado() == null ? null : d.getCooperado().getId())
                .contratoId(d.getContrato() == null ? null : d.getContrato().getId())
                .registradoPorId(d.getRegistradoPorId()).versao(d.getVersao())
                .criadoEm(Modelos.dataHora(d.getCriadoEm())).atualizadoEm(Modelos.dataHora(d.getAtualizadoEm()));
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Despesa registrar(DespesaEntrada r, Ator ator) {
        Despesa d = new Despesa();
        aplicar(d, r.getOrigem(), r.getCategoria(), r.getDescricao(), r.getValor(), r.getDataDespesa(),
                r.getCooperadoId(), r.getContratoId(), ator);
        d.setRegistradoPorId(ator.id());
        repo.save(d);
        return paraResponse(d);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Despesa atualizar(Long id, DespesaAtualizacao r, Ator ator) {
        Despesa d = carregar(id, ator);
        if (r.getVersao() == null) throw new RequisicaoInvalidaException("O campo versao é obrigatório");
        if (!r.getVersao().equals(d.getVersao())) throw new ConflitoException("Versão desatualizada", "versao");
        aplicar(d, r.getOrigem(), r.getCategoria(), r.getDescricao(), r.getValor(), r.getDataDespesa(),
                r.getCooperadoId(), r.getContratoId(), ator);
        repo.saveAndFlush(d);
        return paraResponse(d);
    }

    @Transactional
    public void excluir(Long id, Ator ator) {
        repo.delete(carregar(id, ator));
    }

    @Transactional(readOnly = true)
    public br.ufla.gcc188.cooperativa.api.model.Despesa buscar(Long id, Ator ator) {
        return paraResponse(carregar(id, ator));
    }

    @Transactional(readOnly = true)
    public Page<br.ufla.gcc188.cooperativa.api.model.Despesa> listar(Origem origem, Categoria categoria,
            Long cooperadoId, LocalDate de, LocalDate ate, Ator ator, Pageable pg) {
        return repo.findAll(filtros(origem, categoria, cooperadoId, de, ate, ator), pg).map(DespesaService::paraResponse);
    }

    /** RF-DSP-05: totais por categoria e período (agregação em memória sobre o conjunto filtrado). */
    @Transactional(readOnly = true)
    public DespesaTotais totais(Origem origem, Categoria categoria, Long cooperadoId, LocalDate de, LocalDate ate,
            Ator ator) {
        Map<Categoria, BigDecimal> mapa = new EnumMap<>(Categoria.class);
        BigDecimal total = BigDecimal.ZERO;
        for (Despesa d : repo.findAll(filtros(origem, categoria, cooperadoId, de, ate, ator))) {
            mapa.merge(d.getCategoria(), d.getValor(), BigDecimal::add);
            total = total.add(d.getValor());
        }
        List<TotalPorCategoria> lista = mapa.entrySet().stream()
                .map(e -> new TotalPorCategoria().categoria(e.getKey()).total(e.getValue())).toList();
        return new DespesaTotais().totalGeral(total).porCategoria(lista);
    }

    private Specification<Despesa> filtros(Origem origem, Categoria categoria, Long cooperadoId,
            LocalDate de, LocalDate ate, Ator ator) {
        List<Specification<Despesa>> f = new ArrayList<>();
        f.add(EscopoDoUsuario.<Despesa>de(ator, VIA_COOPERADO, null));
        if (origem != null) f.add((root, q, cb) -> cb.equal(root.get("origem"), origem));
        if (categoria != null) f.add((root, q, cb) -> cb.equal(root.get("categoria"), categoria));
        if (cooperadoId != null) f.add((root, q, cb) -> cb.equal(root.get("cooperado").get("id"), cooperadoId));
        if (de != null) f.add((root, q, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("dataDespesa"), de));
        if (ate != null) f.add((root, q, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("dataDespesa"), ate));
        return Specs.todos(f);
    }

    private Despesa carregar(Long id, Ator ator) {
        Specification<Despesa> spec = Specs.todos(List.of(
                (Specification<Despesa>) (root, q, cb) -> cb.equal(root.get("id"), id),
                EscopoDoUsuario.<Despesa>de(ator, VIA_COOPERADO, null)));
        return repo.findOne(spec).orElseThrow(() -> new NaoEncontradoException("Despesa não encontrada"));
    }

    /** RN08: coerência entre origem, cooperado e contrato; o motorista só lança despesas próprias (RN10). */
    private void aplicar(Despesa d, Origem origem, Categoria categoria, String descricao, BigDecimal valor,
            LocalDate dataDespesa, Long cooperadoId, Long contratoId, Ator ator) {
        if (ator.is(Papel.MOTORISTA)) {
            if (origem != Origem.COOPERADO)
                throw new AccessDeniedException("O motorista só lança despesas de origem COOPERADO");
            if (cooperadoId != null && !cooperadoId.equals(ator.vinculo()))
                throw new AccessDeniedException("O motorista só lança despesas próprias");
            cooperadoId = ator.vinculo();
        }
        Cooperado coop = null;
        Contrato contrato = null;
        if (origem == Origem.COOPERATIVA) {
            if (cooperadoId != null)
                throw new RegraNegocioException("RN08", "cooperado_id", "Despesa da cooperativa não tem cooperado");
            if (contratoId != null)
                throw new RegraNegocioException("RN08", "contrato_id", "Despesa da cooperativa não tem contrato");
        } else {
            if (cooperadoId == null)
                throw new RegraNegocioException("RN08", "cooperado_id", "Despesa de cooperado exige o cooperado");
            coop = cooperados.findById(cooperadoId)
                    .orElseThrow(() -> new RegraNegocioException("RN08", "cooperado_id", "Cooperado não encontrado"));
            if (contratoId != null) {
                contrato = contratos.findById(contratoId)
                        .orElseThrow(() -> new RegraNegocioException("RN08", "contrato_id", "Contrato não encontrado"));
                if (!contrato.getCooperado().getId().equals(coop.getId()))
                    throw new RegraNegocioException("RN08", "contrato_id", "O contrato deve pertencer ao cooperado");
            }
        }
        d.setOrigem(origem);
        d.setCategoria(categoria);
        d.setDescricao(Texto.validar(descricao, "descricao").trim());
        d.setValor(Dinheiro.validarPositivo(valor, "valor"));
        d.setDataDespesa(dataDespesa);
        d.setCooperado(coop);
        d.setContrato(contrato);
    }
}
