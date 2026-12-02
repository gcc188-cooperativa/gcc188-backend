package br.ufla.cooperativa;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufla.cooperativa.clientes.dto.ClienteDtos;
import br.ufla.cooperativa.cooperados.dto.CooperadoDtos;
import br.ufla.cooperativa.contratos.dto.ContratoDtos;
import br.ufla.cooperativa.despesas.dto.DespesaDtos;
import br.ufla.cooperativa.pagamentos.dto.PagamentoDtos;
import br.ufla.cooperativa.relatorios.dto.RelatorioDtos;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DtosTest {

    @Test
    void credenciais() {
        var cc = new ClienteDtos.UsuarioCredenciais("a@b.com", "senha");
        assertThat(cc.email()).isEqualTo("a@b.com");
        assertThat(cc.senha()).isEqualTo("senha");
        var co = new CooperadoDtos.UsuarioCredenciais("c@d.com", "senha");
        assertThat(co.email()).isEqualTo("c@d.com");
        assertThat(co.senha()).isEqualTo("senha");
    }

    @Test
    void cadastrarClienteRequest() {
        var cred = new ClienteDtos.UsuarioCredenciais("a@b.com", "senha");
        var r = new ClienteDtos.CadastrarClienteRequest("N", "52998224725", "1", "c@e.com", null, null, cred);
        assertThat(r.isCredenciaisValidas()).isTrue();
        assertThat(r.emailEfetivo()).isEqualTo("a@b.com");
        assertThat(r.senhaEfetivo()).isEqualTo("senha");
        var r2 = new ClienteDtos.CadastrarClienteRequest("N", "52998224725", "1", "c@e.com", "x@y.com", "s", null);
        assertThat(r2.isCredenciaisValidas()).isTrue();
        assertThat(r2.emailEfetivo()).isEqualTo("x@y.com");
        assertThat(r2.senhaEfetivo()).isEqualTo("s");
        var r3 = new ClienteDtos.CadastrarClienteRequest("N", "52998224725", "1", "c@e.com", null, null, null);
        assertThat(r3.isCredenciaisValidas()).isFalse();
    }

    @Test
    void cadastrarCooperadoRequest() {
        var cred = new CooperadoDtos.UsuarioCredenciais("a@b.com", "senha");
        var r = new CooperadoDtos.CadastrarCooperadoRequest("M", "N", "52998224725", "1", LocalDate.now(), null, null, cred);
        assertThat(r.isCredenciaisValidas()).isTrue();
        assertThat(r.emailEfetivo()).isEqualTo("a@b.com");
        assertThat(r.senhaEfetivo()).isEqualTo("senha");
        var r2 = new CooperadoDtos.CadastrarCooperadoRequest("M", "N", "52998224725", "1", LocalDate.now(), "x@y.com", "s", null);
        assertThat(r2.isCredenciaisValidas()).isTrue();
        assertThat(r2.emailEfetivo()).isEqualTo("x@y.com");
        assertThat(r2.senhaEfetivo()).isEqualTo("s");
        var r3 = new CooperadoDtos.CadastrarCooperadoRequest("M", "N", "52998224725", "1", LocalDate.now(), null, null, null);
        assertThat(r3.isCredenciaisValidas()).isFalse();
    }

    @Test
    void relatorioDtos() {
        var parte = new RelatorioDtos.Parte(1L, "N");
        var venc = new RelatorioDtos.Vencimento(1L, 2L, LocalDate.of(2026, 1, 1), BigDecimal.ONE);
        var linhaPag = new RelatorioDtos.LinhaPagamento(1L, 2L, 1, LocalDate.of(2026, 1, 1), BigDecimal.TEN,
                BigDecimal.ONE, new BigDecimal("9"), br.ufla.cooperativa.pagamentos.StatusPagamento.PREVISTO, null);
        var linhaDesp = new RelatorioDtos.LinhaDespesa(1L, br.ufla.cooperativa.despesas.CategoriaDespesa.COMBUSTIVEL,
                "d", BigDecimal.ONE, LocalDate.of(2026, 1, 1));
        var ext = new RelatorioDtos.ExtratoResponse(parte, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1),
                List.of(linhaPag), List.of(linhaDesp), BigDecimal.TEN, BigDecimal.ONE, new BigDecimal("9"),
                new BigDecimal("9"), BigDecimal.ZERO, BigDecimal.ONE);
        assertThat(ext.cooperado()).isEqualTo(parte);
        assertThat(venc.valorBruto()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(new RelatorioDtos.Indicador(1, BigDecimal.ONE).quantidade()).isEqualTo(1);
        assertThat(new RelatorioDtos.ResumoFinanceiroResponse(null, null, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO).saldo()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(new RelatorioDtos.InadimplenciaResponse(null, 0, BigDecimal.ZERO, List.of(), List.of()).quantidadeTotal()).isZero();
        assertThat(new RelatorioDtos.PainelResponse(0, 0, new RelatorioDtos.Indicador(0, BigDecimal.ZERO),
                new RelatorioDtos.Indicador(0, BigDecimal.ZERO), new RelatorioDtos.Indicador(0, BigDecimal.ZERO),
                0, List.of(venc)).proximosVencimentosLista()).hasSize(1);
    }

    @Test
    void outrosDtos() {
        var totalCat = new DespesaDtos.TotalCategoria(br.ufla.cooperativa.despesas.CategoriaDespesa.COMBUSTIVEL, BigDecimal.ONE);
        var totais = new DespesaDtos.TotaisDespesaResponse(List.of(totalCat), BigDecimal.ONE);
        assertThat(totais.total()).isEqualByComparingTo(BigDecimal.ONE);
        var desp = new DespesaDtos.DespesaResponse(1L, br.ufla.cooperativa.despesas.OrigemDespesa.COOPERADO,
                br.ufla.cooperativa.despesas.CategoriaDespesa.COMBUSTIVEL, "d", BigDecimal.ONE,
                LocalDate.of(2026, 1, 1), 1L, null, 1L, 0L, Instant.now(), Instant.now());
        assertThat(desp.id()).isEqualTo(1L);
        var reprovar = new ContratoDtos.ReprovarRequest("motivo");
        assertThat(reprovar.motivo()).isEqualTo("motivo");
        var baixa = new PagamentoDtos.BaixaRequest(LocalDate.of(2026, 1, 1), "o");
        var repasse = new PagamentoDtos.RepasseRequest(LocalDate.of(2026, 1, 1));
        var estorno = new PagamentoDtos.EstornoRequest("j");
        assertThat(baixa.observacao()).isEqualTo("o");
        assertThat(repasse.dataRepasse()).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(estorno.justificativa()).isEqualTo("j");
    }
}
