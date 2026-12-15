package br.ufla.cooperativa.contratos.service;

import br.ufla.gcc188.cooperativa.api.model.Pagamento;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Porta implementada pelo módulo de pagamentos, para o detalhe do contrato (RF-CTR-09). */
public interface PagamentosDoContrato {
    List<Pagamento> listar(Long contratoId);

    Page<Pagamento> listarPaginado(Long contratoId, Pageable pageable);
}
