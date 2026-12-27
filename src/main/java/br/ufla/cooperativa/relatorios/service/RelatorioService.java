package br.ufla.cooperativa.relatorios.service;

import br.ufla.cooperativa.cooperados.persistence.Cooperado;
import br.ufla.cooperativa.cooperados.persistence.CooperadoRepository;
import br.ufla.cooperativa.despesas.service.DespesaService;
import br.ufla.cooperativa.pagamentos.persistence.Pagamento;
import br.ufla.cooperativa.relatorios.persistence.RelatorioRepository;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.model.ClienteResumo;
import br.ufla.gcc188.cooperativa.api.model.ContratoStatus;
import br.ufla.gcc188.cooperativa.api.model.CooperadoResumo;
import br.ufla.gcc188.cooperativa.api.model.Extrato;
import br.ufla.gcc188.cooperativa.api.model.ExtratoPagamento;
import br.ufla.gcc188.cooperativa.api.model.Inadimplencia;
import br.ufla.gcc188.cooperativa.api.model.InadimplenciaItemCliente;
import br.ufla.gcc188.cooperativa.api.model.InadimplenciaItemCooperado;
import br.ufla.gcc188.cooperativa.api.model.IndicadorQuantidadeValor;
import br.ufla.gcc188.cooperativa.api.model.Indicadores;
import br.ufla.gcc188.cooperativa.api.model.Origem;
import br.ufla.gcc188.cooperativa.api.model.PagamentoStatus;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import br.ufla.gcc188.cooperativa.api.model.ResumoFinanceiro;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RelatorioService {
    private static final LocalDate MIN = LocalDate.of(1900, 1, 1);
    private static final LocalDate MAX = LocalDate.of(9999, 12, 31);

    private final RelatorioRepository repo;
    private final CooperadoRepository cooperados;
    private final TempoNegocio tempo;

    public RelatorioService(RelatorioRepository repo, CooperadoRepository cooperados, TempoNegocio tempo) {
        this.repo = repo;
        this.cooperados = cooperados;
        this.tempo = tempo;
    }

    private static LocalDate ini(LocalDate d) {
        return d == null ? MIN : d;
    }

    private static LocalDate fim(LocalDate d) {
        return d == null ? MAX : d;
    }

    private static BigDecimal bd(Object o) {
        return o == null ? BigDecimal.ZERO : (BigDecimal) o;
    }

    /** RF-REL-01: o motorista só vê o próprio extrato; fora do escopo responde 404 (RN10). */
    public Extrato extrato(Long cooperadoId, LocalDate de, LocalDate ate, Ator ator) {
        if (ator.is(Papel.MOTORISTA) && !cooperadoId.equals(ator.vinculo()))
            throw new NaoEncontradoException("Cooperado não encontrado");
        Cooperado coop = cooperados.findById(cooperadoId)
                .orElseThrow(() -> new NaoEncontradoException("Cooperado não encontrado"));
        if (de != null && ate != null && ate.isBefore(de))
            throw new RequisicaoInvalidaException("data_fim deve ser igual ou posterior a data_inicio");

        List<ExtratoPagamento> pagamentos = repo.pagamentosDoCooperado(cooperadoId, ini(de), fim(ate)).stream()
                .map(r -> new ExtratoPagamento()
                        .pagamentoId((Long) r[0]).contratoId((Long) r[1])
                        .numeroParcela(((Number) r[2]).intValue()).dataVencimento((LocalDate) r[3])
                        .valorBruto((BigDecimal) r[4]).valorTaxa((BigDecimal) r[5])
                        .valorLiquido((BigDecimal) r[6]).status((PagamentoStatus) r[7])
                        .dataRepasse((LocalDate) r[8]))
                .toList();
        List<br.ufla.gcc188.cooperativa.api.model.Despesa> despesas = repo.despesasDoCooperado(cooperadoId, ini(de), fim(ate))
                .stream().map(DespesaService::paraResponse).toList();

        BigDecimal bruto = BigDecimal.ZERO, taxa = BigDecimal.ZERO, liquido = BigDecimal.ZERO;
        BigDecimal aRepassar = BigDecimal.ZERO, repassado = BigDecimal.ZERO;
        for (ExtratoPagamento p : pagamentos) {
            if (p.getStatus() == PagamentoStatus.CANCELADO) continue;
            bruto = bruto.add(p.getValorBruto());
            taxa = taxa.add(p.getValorTaxa());
            liquido = liquido.add(p.getValorLiquido());
            if (p.getStatus() == PagamentoStatus.PAGO) aRepassar = aRepassar.add(p.getValorLiquido());
            if (p.getStatus() == PagamentoStatus.REPASSADO) repassado = repassado.add(p.getValorLiquido());
        }
        BigDecimal totalDespesas = despesas.stream().map(br.ufla.gcc188.cooperativa.api.model.Despesa::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Extrato()
                .cooperado(new CooperadoResumo().id(coop.getId()).matricula(coop.getMatricula()).nome(coop.getNome()))
                .dataInicio(de).dataFim(ate).pagamentos(pagamentos).despesas(despesas)
                .totalBruto(bruto).totalTaxa(taxa).totalLiquido(liquido)
                .totalARepassar(aRepassar).totalRepassado(repassado).totalDespesas(totalDespesas);
    }

    /** RF-REL-02: taxas e a repassar por data de baixa; repassados por data de repasse; saldo = taxas − despesas da cooperativa. */
    public ResumoFinanceiro resumo(LocalDate de, LocalDate ate) {
        if (de != null && ate != null && ate.isBefore(de))
            throw new RequisicaoInvalidaException("data_fim deve ser igual ou posterior a data_inicio");
        BigDecimal taxas = repo.somaPagamentos("valorTaxa", "dataBaixa",
                List.of(PagamentoStatus.PAGO, PagamentoStatus.REPASSADO), ini(de), fim(ate));
        BigDecimal aRepassar = repo.somaPagamentos("valorLiquido", "dataBaixa", List.of(PagamentoStatus.PAGO), ini(de), fim(ate));
        BigDecimal repassados = repo.somaPagamentos("valorLiquido", "dataRepasse", List.of(PagamentoStatus.REPASSADO), ini(de), fim(ate));
        BigDecimal despesas = repo.somaDespesas(Origem.COOPERATIVA, ini(de), fim(ate));
        return new ResumoFinanceiro()
                .dataInicio(de).dataFim(ate).taxasArrecadadas(taxas).aRepassar(aRepassar).repassado(repassados)
                .despesasCooperativa(despesas).saldo(taxas.subtract(despesas));
    }

    /** RF-REL-03: pagamentos PREVISTO vencidos e com vencimento no período, agrupados por Cliente e Cooperado. */
    public Inadimplencia inadimplencia(LocalDate de, LocalDate ate) {
        if (de != null && ate != null && ate.isBefore(de))
            throw new RequisicaoInvalidaException("data_fim deve ser igual ou posterior a data_inicio");
        LocalDate hoje = tempo.hoje();
        LocalDate inicio = ini(de), fim = fim(ate);
        List<InadimplenciaItemCliente> porCliente = repo.inadimplenciaPorCliente(hoje, inicio, fim).stream()
                .map(r -> new InadimplenciaItemCliente()
                        .cliente(new ClienteResumo().id((Long) r[0]).nome((String) r[1]).documento((String) r[2]))
                        .quantidade(((Number) r[3]).intValue()).valorTotal(bd(r[4])))
                .toList();
        List<InadimplenciaItemCooperado> porCooperado = repo.inadimplenciaPorCooperado(hoje, inicio, fim).stream()
                .map(r -> new InadimplenciaItemCooperado()
                        .cooperado(new CooperadoResumo().id((Long) r[0]).nome((String) r[1]).matricula((String) r[2]))
                        .quantidade(((Number) r[3]).intValue()).valorTotal(bd(r[4])))
                .toList();
        int qtd = porCliente.stream().mapToInt(InadimplenciaItemCliente::getQuantidade).sum();
        BigDecimal total = porCliente.stream().map(InadimplenciaItemCliente::getValorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Inadimplencia().referencia(hoje).quantidadeTotal(qtd).valorTotal(total)
                .porCliente(porCliente).porCooperado(porCooperado);
    }

    /** RF-REL-04: indicadores restritos ao escopo do papel (motorista: seu cooperado; cliente: seu cliente). */
    public Indicadores painel(Ator ator) {
        long coop = ator.is(Papel.MOTORISTA) && ator.vinculo() != null ? ator.vinculo() : 0L;
        long cli = ator.is(Papel.CLIENTE) && ator.vinculo() != null ? ator.vinculo() : 0L;
        if ((ator.is(Papel.MOTORISTA) || ator.is(Papel.CLIENTE)) && ator.vinculo() == null) {
            return new Indicadores().contratosPendentesAprovacao(0).contratosAtivos(0)
                    .pagamentosAReceber(new IndicadorQuantidadeValor().quantidade(0).valor(BigDecimal.ZERO))
                    .pagamentosEmAtraso(new IndicadorQuantidadeValor().quantidade(0).valor(BigDecimal.ZERO))
                    .pagamentosARepassar(new IndicadorQuantidadeValor().quantidade(0).valor(BigDecimal.ZERO))
                    .quantidadeProximosVencimentos(0).proximosVencimentos(List.of());
        }
        LocalDate hoje = tempo.hoje();
        IndicadorQuantidadeValor aReceber = indicador(PagamentoStatus.PREVISTO, hoje, MAX, coop, cli);
        IndicadorQuantidadeValor emAtraso = indicador(PagamentoStatus.PREVISTO, MIN, hoje.minusDays(1), coop, cli);
        IndicadorQuantidadeValor aRepassar = indicador(PagamentoStatus.PAGO, MIN, MAX, coop, cli);
        List<br.ufla.gcc188.cooperativa.api.model.Pagamento> proximos = repo
                .proximosVencimentos(hoje, hoje.plusDays(7), coop, cli, 5).stream()
                .map(p -> paraPagamento(p, hoje)).toList();
        IndicadorQuantidadeValor semana = indicador(PagamentoStatus.PREVISTO, hoje, hoje.plusDays(7), coop, cli);
        return new Indicadores()
                .contratosPendentesAprovacao((int) repo.contarContratos(ContratoStatus.PENDENTE_APROVACAO, coop, cli))
                .contratosAtivos((int) repo.contarContratos(ContratoStatus.ATIVO, coop, cli))
                .pagamentosAReceber(aReceber).pagamentosEmAtraso(emAtraso).pagamentosARepassar(aRepassar)
                .quantidadeProximosVencimentos(semana.getQuantidade()).proximosVencimentos(proximos);
    }

    private static br.ufla.gcc188.cooperativa.api.model.Pagamento paraPagamento(Pagamento p, LocalDate hoje) {
        boolean atraso = p.getStatus() == PagamentoStatus.PREVISTO && p.getDataVencimento().isBefore(hoje);
        return new br.ufla.gcc188.cooperativa.api.model.Pagamento()
                .id(p.getId()).contratoId(p.getContrato().getId()).numeroParcela(p.getNumeroParcela())
                .dataVencimento(p.getDataVencimento()).valorBruto(p.getValorBruto()).valorTaxa(p.getValorTaxa())
                .valorLiquido(p.getValorLiquido()).status(p.getStatus()).emAtraso(atraso)
                .dataBaixa(p.getDataBaixa()).baixadoPorId(p.getBaixadoPorId()).dataRepasse(p.getDataRepasse())
                .repassadoPorId(p.getRepassadoPorId()).observacao(p.getObservacao()).versao(p.getVersao())
                .criadoEm(Modelos.dataHora(p.getCriadoEm())).atualizadoEm(Modelos.dataHora(p.getAtualizadoEm()));
    }

    private IndicadorQuantidadeValor indicador(PagamentoStatus status, LocalDate de, LocalDate ate, long coop, long cli) {
        Object[] r = repo.agregarPagamentos(status, de, ate, coop, cli);
        return new IndicadorQuantidadeValor().quantidade(((Number) r[0]).intValue()).valor(bd(r[1]));
    }
}
