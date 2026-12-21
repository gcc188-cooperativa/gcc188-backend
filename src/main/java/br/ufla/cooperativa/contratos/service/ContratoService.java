package br.ufla.cooperativa.contratos.service;

import br.ufla.cooperativa.clientes.persistence.Cliente;
import br.ufla.cooperativa.clientes.persistence.ClienteRepository;
import br.ufla.cooperativa.contratos.persistence.Contrato;
import br.ufla.cooperativa.contratos.persistence.ContratoRepository;
import br.ufla.cooperativa.contratos.service.ContratoEstados.Acao;
import br.ufla.cooperativa.cooperados.persistence.Cooperado;
import br.ufla.cooperativa.cooperados.persistence.CooperadoRepository;
import br.ufla.cooperativa.shared.*;
import br.ufla.gcc188.cooperativa.api.model.ClienteResumo;
import br.ufla.gcc188.cooperativa.api.model.ContratoAtualizacao;
import br.ufla.gcc188.cooperativa.api.model.ContratoDetalhe;
import br.ufla.gcc188.cooperativa.api.model.ContratoEntrada;
import br.ufla.gcc188.cooperativa.api.model.ContratoStatus;
import br.ufla.gcc188.cooperativa.api.model.CooperadoResumo;
import br.ufla.gcc188.cooperativa.api.model.Modalidade;
import br.ufla.gcc188.cooperativa.api.model.Pagamento;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import br.ufla.gcc188.cooperativa.api.model.TaxaTipo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContratoService {
    private static final List<String> VIA_COOPERADO = List.of("cooperado", "id");
    private static final List<String> VIA_CLIENTE = List.of("cliente", "id");

    private final ContratoRepository repo;
    private final CooperadoRepository cooperados;
    private final ClienteRepository clientes;
    private final ApplicationEventPublisher publisher;
    private final PendenciasFinanceiras pendencias;
    private final PagamentosDoContrato pagamentos;
    private final TempoNegocio tempo;

    public ContratoService(ContratoRepository repo, CooperadoRepository cooperados, ClienteRepository clientes,
            ApplicationEventPublisher publisher, PendenciasFinanceiras pendencias, PagamentosDoContrato pagamentos,
            TempoNegocio tempo) {
        this.repo = repo;
        this.cooperados = cooperados;
        this.clientes = clientes;
        this.publisher = publisher;
        this.pendencias = pendencias;
        this.pagamentos = pagamentos;
        this.tempo = tempo;
    }

    public static br.ufla.gcc188.cooperativa.api.model.Contrato paraResponse(Contrato c) {
        return new br.ufla.gcc188.cooperativa.api.model.Contrato()
                .id(c.getId()).cooperadoId(c.getCooperado().getId()).clienteId(c.getCliente().getId())
                .descricao(c.getDescricao()).valorTotal(c.getValorTotal()).modalidade(c.getModalidade())
                .numParcelas(c.getNumParcelas()).diaVencimento(c.getDiaVencimento()).dataInicio(c.getDataInicio())
                .dataFim(c.getDataFim()).taxaTipo(c.getTaxaTipo()).taxaValor(c.getTaxaValor())
                .status(c.getStatus()).motivoReprovacao(c.getMotivoReprovacao()).criadoPorId(c.getCriadoPorId())
                .aprovadoPorId(c.getAprovadoPorId()).aprovadoEm(Modelos.dataHora(c.getAprovadoEm()))
                .versao(c.getVersao()).criadoEm(Modelos.dataHora(c.getCriadoEm()))
                .atualizadoEm(Modelos.dataHora(c.getAtualizadoEm()));
    }

    public static ContratoDetalhe paraDetalhe(Contrato c, List<Pagamento> parcelas) {
        return new ContratoDetalhe()
                .id(c.getId()).cooperadoId(c.getCooperado().getId()).clienteId(c.getCliente().getId())
                .descricao(c.getDescricao()).valorTotal(c.getValorTotal()).modalidade(c.getModalidade())
                .numParcelas(c.getNumParcelas()).diaVencimento(c.getDiaVencimento()).dataInicio(c.getDataInicio())
                .dataFim(c.getDataFim()).taxaTipo(c.getTaxaTipo()).taxaValor(c.getTaxaValor())
                .status(c.getStatus()).motivoReprovacao(c.getMotivoReprovacao()).criadoPorId(c.getCriadoPorId())
                .aprovadoPorId(c.getAprovadoPorId()).aprovadoEm(Modelos.dataHora(c.getAprovadoEm()))
                .versao(c.getVersao()).criadoEm(Modelos.dataHora(c.getCriadoEm()))
                .atualizadoEm(Modelos.dataHora(c.getAtualizadoEm()))
                .cooperado(new CooperadoResumo().id(c.getCooperado().getId())
                        .matricula(c.getCooperado().getMatricula()).nome(c.getCooperado().getNome()))
                .cliente(new ClienteResumo().id(c.getCliente().getId()).nome(c.getCliente().getNome())
                        .documento(c.getCliente().getDocumento()))
                .pagamentos(parcelas);
    }

    // ---------------------------------------------------------------- consultas

    /** Carrega o contrato dentro do escopo do usuário; fora do escopo responde 404 (RN10). */
    @Transactional(readOnly = true)
    public Contrato carregar(Long id, Ator ator) {
        Specification<Contrato> spec = Specs.todos(List.of(
                (Specification<Contrato>) (root, q, cb) -> cb.equal(root.get("id"), id),
                EscopoDoUsuario.<Contrato>de(ator, VIA_COOPERADO, VIA_CLIENTE)));
        return repo.findOne(spec).orElseThrow(() -> new NaoEncontradoException("Contrato não encontrado"));
    }

    @Transactional(readOnly = true)
    public ContratoDetalhe detalhar(Long id, Ator ator) {
        Contrato c = carregar(id, ator);
        return paraDetalhe(c, pagamentos.listar(c.getId()));
    }

    @Transactional(readOnly = true)
    public Page<br.ufla.gcc188.cooperativa.api.model.Contrato> listar(ContratoStatus status, Long cooperadoId,
            Long clienteId, LocalDate de, LocalDate ate, Ator ator, Pageable pg) {
        List<Specification<Contrato>> f = new ArrayList<>();
        f.add(EscopoDoUsuario.<Contrato>de(ator, VIA_COOPERADO, VIA_CLIENTE));
        if (status != null) f.add((root, q, cb) -> cb.equal(root.get("status"), status));
        if (cooperadoId != null) f.add((root, q, cb) -> cb.equal(root.get("cooperado").get("id"), cooperadoId));
        if (clienteId != null) f.add((root, q, cb) -> cb.equal(root.get("cliente").get("id"), clienteId));
        if (de != null) f.add((root, q, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("dataInicio"), de));
        if (ate != null) f.add((root, q, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("dataInicio"), ate));
        return repo.findAll(Specs.todos(f), pg).map(ContratoService::paraResponse);
    }

    @Transactional(readOnly = true)
    public Page<Pagamento> listarPagamentos(Long contratoId, Ator ator, Pageable pg) {
        carregar(contratoId, ator); // 404 se o contrato estiver fora do escopo
        return pagamentos.listarPaginado(contratoId, pg);
    }

    // ---------------------------------------------------------------- rascunho

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Contrato criar(ContratoEntrada r, Ator ator) {
        garantirCooperadoDoMotorista(r.getCooperadoId(), ator);
        Contrato c = new Contrato();
        aplicar(c, r.getCooperadoId(), r.getClienteId(), r.getDescricao(), r.getValorTotal(), r.getModalidade(),
                r.getNumParcelas(), r.getDiaVencimento(), r.getDataInicio(), r.getDataFim(), r.getTaxaTipo(),
                r.getTaxaValor());
        c.setStatus(ContratoStatus.RASCUNHO);
        c.setCriadoPorId(ator.id());
        repo.save(c);
        return paraResponse(c);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Contrato atualizar(Long id, ContratoAtualizacao r, Ator ator) {
        Contrato c = carregar(id, ator);
        if (c.getStatus() != ContratoStatus.RASCUNHO)
            throw new ConflitoException("Somente contratos em RASCUNHO são editáveis (RN12)", null);
        if (r.getVersao() == null) throw new RequisicaoInvalidaException("O campo versao é obrigatório");
        if (!r.getVersao().equals(c.getVersao())) throw new ConflitoException("Versão desatualizada", "versao");
        garantirCooperadoDoMotorista(r.getCooperadoId(), ator);
        aplicar(c, r.getCooperadoId(), r.getClienteId(), r.getDescricao(), r.getValorTotal(), r.getModalidade(),
                r.getNumParcelas(), r.getDiaVencimento(), r.getDataInicio(), r.getDataFim(), r.getTaxaTipo(),
                r.getTaxaValor());
        repo.saveAndFlush(c);
        return paraResponse(c);
    }

    @Transactional
    public void excluir(Long id, Ator ator) {
        Contrato c = carregar(id, ator);
        if (c.getStatus() != ContratoStatus.RASCUNHO)
            throw new ConflitoException("Somente contratos em RASCUNHO podem ser excluídos (RN11)", null);
        repo.delete(c);
    }

    // ---------------------------------------------------------------- transições (RN12)

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Contrato submeter(Long id, Ator ator) {
        Contrato c = carregar(id, ator);
        ContratoStatus destino = ContratoEstados.aplicar(c.getStatus(), Acao.SUBMETER);
        validarCompletude(c);
        c.setStatus(destino);
        c.setMotivoReprovacao(null);
        repo.saveAndFlush(c);
        return paraResponse(c);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Contrato aprovar(Long id, Ator ator) {
        Contrato c = carregar(id, ator);
        ContratoStatus destino = ContratoEstados.aplicar(c.getStatus(), Acao.APROVAR);
        if (ator.id().equals(c.getCriadoPorId()))
            throw new RegraNegocioException("RN12", null, "Quem elabora o contrato não pode aprová-lo");
        validarCompletude(c);
        c.setStatus(destino);
        c.setAprovadoPorId(ator.id());
        c.setAprovadoEm(tempo.agora());
        repo.saveAndFlush(c);
        publisher.publishEvent(new ContratoAprovado(c));
        return paraResponse(c);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Contrato reprovar(Long id, String motivo, Ator ator) {
        Contrato c = carregar(id, ator);
        c.setStatus(ContratoEstados.aplicar(c.getStatus(), Acao.REPROVAR));
        c.setMotivoReprovacao(Texto.validar(motivo, "motivo").trim());
        repo.saveAndFlush(c);
        return paraResponse(c);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Contrato encerrar(Long id, Ator ator) {
        Contrato c = carregar(id, ator);
        ContratoStatus destino = ContratoEstados.aplicar(c.getStatus(), Acao.ENCERRAR);
        if (pendencias.temPendencias(c.getId()))
            throw new ConflitoException("Há pagamentos previstos ou pagos sem repasse (RN06)", null);
        c.setStatus(destino);
        repo.saveAndFlush(c);
        return paraResponse(c);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Contrato cancelar(Long id, Ator ator) {
        Contrato c = carregar(id, ator);
        c.setStatus(ContratoEstados.aplicar(c.getStatus(), Acao.CANCELAR));
        repo.saveAndFlush(c);
        publisher.publishEvent(new ContratoCancelado(c.getId()));
        return paraResponse(c);
    }

    // ---------------------------------------------------------------- regras

    private void garantirCooperadoDoMotorista(Long cooperadoId, Ator ator) {
        if (ator.is(Papel.MOTORISTA) && !cooperadoId.equals(ator.vinculo()))
            throw new AccessDeniedException("O motorista só pode elaborar contratos próprios");
    }

    /** Validações estruturais (RN01, RN02, RN05, RN13). O limite da taxa (RN03) é verificado ao submeter. */
    private void aplicar(Contrato c, Long cooperadoId, Long clienteId, String descricao, BigDecimal valorTotal,
            Modalidade modalidade, Integer numParcelas, Integer diaVencimento, LocalDate dataInicio, LocalDate dataFim,
            TaxaTipo taxaTipo, BigDecimal taxaValor) {
        Cooperado coop = cooperados.findById(cooperadoId)
                .orElseThrow(() -> new RegraNegocioException("RN01", "cooperado_id", "Cooperado não encontrado"));
        Cliente cli = clientes.findById(clienteId)
                .orElseThrow(() -> new RegraNegocioException("RN01", "cliente_id", "Cliente não encontrado"));
        if (!coop.isAtivo()) throw new RegraNegocioException("RN13", "cooperado_id", "Cooperado inativo");
        if (!cli.isAtivo()) throw new RegraNegocioException("RN13", "cliente_id", "Cliente inativo");
        if (dataFim != null && dataFim.isBefore(dataInicio))
            throw new RegraNegocioException("DATAS", "data_fim", "data_fim deve ser igual ou posterior a data_inicio");
        if (taxaTipo == TaxaTipo.PERCENTUAL && taxaValor.compareTo(BigDecimal.valueOf(100)) > 0)
            throw new RegraNegocioException("RN02", "taxa_valor", "A taxa percentual deve ser de no máximo 100");

        int n;
        Integer dia;
        if (modalidade == Modalidade.UNICO) {
            if (numParcelas != null && numParcelas != 1)
                throw new RegraNegocioException("RN05", "num_parcelas", "Contrato ÚNICO tem exatamente 1 parcela");
            n = 1;
            dia = null;
        } else {
            n = numParcelas == null ? 0 : numParcelas;
            if (n < 2) throw new RegraNegocioException("RN05", "num_parcelas", "Contrato MENSAL exige 2 ou mais parcelas");
            if (diaVencimento == null)
                throw new RegraNegocioException("RN05", "dia_vencimento", "Contrato MENSAL exige o dia de vencimento");
            dia = diaVencimento;
        }
        c.setCooperado(coop);
        c.setCliente(cli);
        c.setDescricao(Texto.validar(descricao, "descricao").trim());
        c.setValorTotal(Dinheiro.validarPositivo(valorTotal, "valor_total"));
        c.setModalidade(modalidade);
        c.setNumParcelas(n);
        c.setDiaVencimento(dia);
        c.setDataInicio(dataInicio);
        c.setDataFim(dataFim);
        c.setTaxaTipo(taxaTipo);
        c.setTaxaValor(Dinheiro.validarPositivo(taxaValor, "taxa_valor"));
    }

    /** Completude para submeter e aprovar: parcelas positivas e taxa dentro do valor bruto de cada parcela. */
    private void validarCompletude(Contrato c) {
        if (!c.getCooperado().isAtivo()) throw new RegraNegocioException("RN13", "cooperado_id", "Cooperado inativo");
        if (!c.getCliente().isAtivo()) throw new RegraNegocioException("RN13", "cliente_id", "Cliente inativo");
        for (BigDecimal bruto : Parcelamento.dividir(c.getValorTotal(), c.getNumParcelas())) {
            if (bruto.signum() <= 0)
                throw new RegraNegocioException("RN05", "valor_total", "O valor total é insuficiente para o número de parcelas");
            TaxaCalculadora.calcular(c.getTaxaTipo(), c.getTaxaValor(), bruto);
        }
    }
}
