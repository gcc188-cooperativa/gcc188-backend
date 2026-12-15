package br.ufla.cooperativa.pagamentos;

import br.ufla.gcc188.cooperativa.api.model.PagamentoStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufla.cooperativa.contratos.persistence.Contrato;
import br.ufla.cooperativa.contratos.service.ContratoAprovado;
import br.ufla.cooperativa.contratos.service.ContratoCancelado;
import br.ufla.cooperativa.pagamentos.persistence.Pagamento;
import br.ufla.cooperativa.pagamentos.persistence.PagamentoRepository;
import br.ufla.cooperativa.pagamentos.service.CronogramaPagamentos;
import br.ufla.cooperativa.pagamentos.service.PagamentoEventos;
import br.ufla.cooperativa.pagamentos.service.PagamentosAdapter;
import java.util.List;
import org.junit.jupiter.api.Test;

class PagamentoComponentesTest {

    @Test
    void eventosAprovamECancelamParcelasPrevistas() {
        PagamentoRepository repo = mock(PagamentoRepository.class);
        CronogramaPagamentos cronograma = mock(CronogramaPagamentos.class);
        PagamentoEventos eventos = new PagamentoEventos(repo, cronograma);

        Contrato contrato = new Contrato();
        contrato.setId(1L);
        Pagamento gerado = new Pagamento();
        when(cronograma.gerar(contrato)).thenReturn(List.of(gerado));
        eventos.aoAprovar(new ContratoAprovado(contrato));
        verify(repo).saveAll(List.of(gerado));

        Pagamento previsto = new Pagamento();
        previsto.setStatus(PagamentoStatus.PREVISTO);
        when(repo.findByContratoIdAndStatus(1L, PagamentoStatus.PREVISTO)).thenReturn(List.of(previsto));
        eventos.aoCancelar(new ContratoCancelado(1L));
        assertThat(previsto.getStatus()).isEqualTo(PagamentoStatus.CANCELADO);
    }

    @Test
    void adapterConsultaPendenciasEListaParcelas() {
        PagamentoRepository repo = mock(PagamentoRepository.class);
        PagamentosAdapter adapter = new PagamentosAdapter(repo);

        when(repo.existsByContratoIdAndStatusIn(1L,
                List.of(PagamentoStatus.PREVISTO, PagamentoStatus.PAGO))).thenReturn(true, false);
        assertThat(adapter.temPendencias(1L)).isTrue();
        assertThat(adapter.temPendencias(1L)).isFalse();

        Contrato contrato = new Contrato();
        contrato.setId(2L);
        Pagamento p = new Pagamento();
        p.setId(9L);
        p.setContrato(contrato);
        p.setNumeroParcela(1);
        p.setStatus(PagamentoStatus.PREVISTO);
        when(repo.findByContratoIdOrderByNumeroParcela(2L)).thenReturn(List.of(p));
        assertThat(adapter.listar(2L)).hasSize(1);
    }
}
