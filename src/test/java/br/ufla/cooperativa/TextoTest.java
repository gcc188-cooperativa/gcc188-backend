package br.ufla.cooperativa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufla.cooperativa.shared.CampoInvalidoException;
import br.ufla.cooperativa.shared.Texto;
import org.junit.jupiter.api.Test;

class TextoTest {

    @Test
    void aceitaTextoNormalENulo() {
        assertThat(Texto.validar(null, "descricao")).isNull();
        assertThat(Texto.validar("Abastecimento", "descricao")).isEqualTo("Abastecimento");
    }

    @Test
    void rejeitaCaractereNuloComCampoInvalido() {
        assertThatThrownBy(() -> Texto.validar("00\u000000", "descricao"))
                .isInstanceOfSatisfying(CampoInvalidoException.class, ex -> {
                    assertThat(ex.getMessage()).contains("caractere nulo");
                    assertThat(ex.getCampos()).containsExactly(
                            java.util.Map.of("campo", "descricao", "mensagem", "não pode conter caractere nulo"));
                });
    }
}
