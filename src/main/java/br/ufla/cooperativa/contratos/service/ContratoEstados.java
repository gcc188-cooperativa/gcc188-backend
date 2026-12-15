package br.ufla.cooperativa.contratos.service;

import br.ufla.gcc188.cooperativa.api.model.ContratoStatus;
import br.ufla.cooperativa.shared.ConflitoException;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import java.util.Map;

/** RN12: mapa de transições permitidas por estado e papel. */
public final class ContratoEstados {
    private ContratoEstados() {}

    public enum Acao { SUBMETER, APROVAR, REPROVAR, ENCERRAR, CANCELAR }

    private static final Map<ContratoStatus, Map<Acao, ContratoStatus>> TRANSICOES = Map.of(
            ContratoStatus.RASCUNHO, Map.of(Acao.SUBMETER, ContratoStatus.PENDENTE_APROVACAO, Acao.CANCELAR, ContratoStatus.CANCELADO),
            ContratoStatus.PENDENTE_APROVACAO, Map.of(Acao.APROVAR, ContratoStatus.ATIVO, Acao.REPROVAR, ContratoStatus.RASCUNHO,
                    Acao.CANCELAR, ContratoStatus.CANCELADO),
            ContratoStatus.ATIVO, Map.of(Acao.ENCERRAR, ContratoStatus.ENCERRADO, Acao.CANCELAR, ContratoStatus.CANCELADO),
            ContratoStatus.ENCERRADO, Map.of(),
            ContratoStatus.CANCELADO, Map.of());

    public static ContratoStatus aplicar(ContratoStatus atual, Acao acao) {
        ContratoStatus destino = TRANSICOES.get(atual).get(acao);
        if (destino == null) {
            throw new ConflitoException("Transição inválida: " + acao + " a partir de " + atual + " (RN12)", null);
        }
        return destino;
    }

    public static boolean permitida(Papel papel, Acao acao) {
        return switch (acao) {
            case SUBMETER -> papel == Papel.MOTORISTA || papel == Papel.ADMINISTRADOR;
            default -> papel == Papel.ADMINISTRADOR;
        };
    }
}
