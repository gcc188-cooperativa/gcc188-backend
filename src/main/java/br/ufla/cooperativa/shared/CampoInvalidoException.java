package br.ufla.cooperativa.shared;

import java.util.List;
import java.util.Map;

/** Campo com formato ou valor fora do contrato: HTTP 400 com {@code campos_invalidos} (Design, tratamento de erros). */
public class CampoInvalidoException extends RuntimeException {
    private final List<Map<String, String>> campos;

    public CampoInvalidoException(String campo, String mensagem) {
        super(mensagem);
        this.campos = List.of(Map.of("campo", campo, "mensagem", mensagem));
    }

    public List<Map<String, String>> getCampos() {
        return campos;
    }
}
