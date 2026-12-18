package br.ufla.cooperativa.shared;

import java.math.BigDecimal;

/**
 * Valores monetários do contrato e do banco ({@code NUMERIC(12,2)}, Design): positivos, com no máximo duas
 * casas decimais e até 9.999.999.999,99. Fora disso o campo é inválido (400 com {@code campos_invalidos}),
 * em vez de estourar a coluna e virar 409 de integridade.
 */
public final class Dinheiro {
    /** Maior valor representável em {@code NUMERIC(12,2)}. */
    public static final BigDecimal MAXIMO = new BigDecimal("9999999999.99");

    private Dinheiro() {}

    public static BigDecimal validarPositivo(BigDecimal valor, String campo) {
        if (valor == null) throw new CampoInvalidoException(campo, "obrigatório");
        if (valor.signum() <= 0) throw new CampoInvalidoException(campo, "deve ser maior que zero");
        if (valor.stripTrailingZeros().scale() > 2)
            throw new CampoInvalidoException(campo, "deve ter no máximo duas casas decimais");
        if (valor.compareTo(MAXIMO) > 0)
            throw new CampoInvalidoException(campo, "deve ser menor ou igual a " + MAXIMO.toPlainString());
        return valor;
    }
}
