package br.ufla.cooperativa.shared;

/**
 * Validação de textos recebidos pela API. O PostgreSQL não aceita o caractere nulo (U+0000) em
 * colunas de texto; rejeitá-lo aqui evita que a falha de UTF-8 vire 409 de integridade.
 */
public final class Texto {
    private Texto() {}

    public static String validar(String valor, String campo) {
        if (valor != null && valor.indexOf('\0') >= 0)
            throw new CampoInvalidoException(campo, "não pode conter caractere nulo");
        return valor;
    }
}
