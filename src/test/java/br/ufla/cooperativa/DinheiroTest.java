package br.ufla.cooperativa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufla.cooperativa.shared.CampoInvalidoException;
import br.ufla.cooperativa.shared.Dinheiro;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DinheiroTest {

    @Test
    void aceitaValoresDentroDoLimiteComAteDuasCasas() {
        assertThat(Dinheiro.validarPositivo(new BigDecimal("0.01"), "valor")).isEqualByComparingTo("0.01");
        assertThat(Dinheiro.validarPositivo(new BigDecimal("1234.50"), "valor")).isEqualByComparingTo("1234.50");
        assertThat(Dinheiro.validarPositivo(new BigDecimal("9999999999.99"), "valor"))
                .isEqualByComparingTo("9999999999.99");
        assertThat(Dinheiro.validarPositivo(new BigDecimal("1.2300"), "valor")).isEqualByComparingTo("1.23");
    }

    @Test
    void rejeitaNuloZeroNegativoMaisDeDuasCasasEAcimaDoLimite() {
        assertThatThrownBy(() -> Dinheiro.validarPositivo(null, "valor"))
                .isInstanceOf(CampoInvalidoException.class).hasMessageContaining("obrigatório");
        assertThatThrownBy(() -> Dinheiro.validarPositivo(new BigDecimal("0"), "valor"))
                .isInstanceOf(CampoInvalidoException.class).hasMessageContaining("maior que zero");
        assertThatThrownBy(() -> Dinheiro.validarPositivo(new BigDecimal("-1.00"), "valor"))
                .isInstanceOf(CampoInvalidoException.class).hasMessageContaining("maior que zero");
        assertThatThrownBy(() -> Dinheiro.validarPositivo(new BigDecimal("10.005"), "valor"))
                .isInstanceOf(CampoInvalidoException.class).hasMessageContaining("duas casas");
        assertThatThrownBy(() -> Dinheiro.validarPositivo(new BigDecimal("10000000000.00"), "valor"))
                .isInstanceOf(CampoInvalidoException.class).hasMessageContaining("9999999999.99");
    }

}
