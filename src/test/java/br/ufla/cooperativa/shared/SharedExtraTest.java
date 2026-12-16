package br.ufla.cooperativa.shared;

import br.ufla.gcc188.cooperativa.api.model.Papel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class SharedExtraTest {

    @AfterEach
    void limpar() {
        MDC.clear();
    }

    @Test
    void exceptionHandlerCobreBranches() throws Exception {
        ApiExceptionHandler h = new ApiExceptionHandler();
        MDC.put("correlation_id", "corr-1");

        BeanPropertyBindingResult br = new BeanPropertyBindingResult(new Object(), "objeto");
        br.addError(new FieldError("objeto", "nomeComposto", null, false, null, null, null));
        MethodParameter parametro = new MethodParameter(String.class.getDeclaredMethod("length"), -1);
        var validacao = h.validacao(new MethodArgumentNotValidException(parametro, br));
        assertThat(validacao.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(validacao.getBody().getProperties())
                .containsKeys("campos_invalidos", "correlation_id");
        assertThat(validacao.getBody().getProperties().get("campos_invalidos").toString())
                .contains("nome_composto", "inválido");

        assertThat(h.corpo(new HttpMessageNotReadableException("x", (HttpInputMessage) null)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(h.tipo(new MethodArgumentTypeMismatchException("x", Long.class, "id", null, null)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(h.spring(new HttpRequestMethodNotSupportedException("POST")).getStatusCode())
                .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(h.spring(new NoResourceFoundException(HttpMethod.GET, "/x", "x")).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(h.spring(new ErroSemDetalhe()).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        var malformado = h.parametroMalformado(
                new org.apache.tomcat.util.http.InvalidParameterException("Invalid chunk"));
        assertThat(malformado.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(malformado.getBody().getTitle()).isEqualTo("Requisição inválida");
    }

    @Test
    void problemaHttpCobreCorrelacaoEControle() throws Exception {
        MDC.put("correlation_id", "corr-json");
        var resp = new org.springframework.mock.web.MockHttpServletResponse();
        ProblemaHttp.escrever(resp, 403, "t\u0001tulo\"", "detalhe\\", null);
        assertThat(resp.getContentAsString())
                .contains("correlation_id", "corr-json", "t tulo\\\"", "detalhe\\\\");
    }

    @Test
    void escopoTodasAsVariantes() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        Root<Object> root = mock(Root.class);
        Path<Object> cooperado = mock(Path.class);
        Path<Object> cliente = mock(Path.class);
        Path<Object> id = mock(Path.class);
        Predicate conj = mock(Predicate.class);
        Predicate disj = mock(Predicate.class);
        Predicate igual = mock(Predicate.class);

        when(root.get("cooperado")).thenReturn(cooperado);
        when(root.get("cliente")).thenReturn(cliente);
        when(cooperado.get("id")).thenReturn(id);
        when(cliente.get("id")).thenReturn(id);
        when(cb.conjunction()).thenReturn(conj);
        when(cb.disjunction()).thenReturn(disj);
        when(cb.equal(any(jakarta.persistence.criteria.Expression.class), any(Object.class))).thenReturn(igual);

        List<String> viaCoop = List.of("cooperado", "id");
        List<String> viaCli = List.of("cliente", "id");

        assertThat(EscopoDoUsuario.de(new Ator(1L, Papel.ADMINISTRADOR, null), viaCoop, viaCli)
                .toPredicate(root, query, cb)).isSameAs(conj);
        assertThat(EscopoDoUsuario.de(new Ator(1L, Papel.FINANCEIRO, null), viaCoop, viaCli)
                .toPredicate(root, query, cb)).isSameAs(conj);
        assertThat(EscopoDoUsuario.de(new Ator(1L, Papel.MOTORISTA, null), viaCoop, viaCli)
                .toPredicate(root, query, cb)).isSameAs(disj);
        assertThat(EscopoDoUsuario.de(new Ator(1L, Papel.MOTORISTA, 7L), null, viaCli)
                .toPredicate(root, query, cb)).isSameAs(disj);
        assertThat(EscopoDoUsuario.de(new Ator(1L, Papel.MOTORISTA, 7L), viaCoop, viaCli)
                .toPredicate(root, query, cb)).isSameAs(igual);
        assertThat(EscopoDoUsuario.de(new Ator(1L, Papel.CLIENTE, null), viaCoop, viaCli)
                .toPredicate(root, query, cb)).isSameAs(disj);
        assertThat(EscopoDoUsuario.de(new Ator(1L, Papel.CLIENTE, 9L), viaCoop, null)
                .toPredicate(root, query, cb)).isSameAs(disj);
        assertThat(EscopoDoUsuario.de(new Ator(1L, Papel.CLIENTE, 9L), viaCoop, viaCli)
                .toPredicate(root, query, cb)).isSameAs(igual);
    }

    private static final class ErroSemDetalhe extends RuntimeException implements ErrorResponse {
        @Override
        public org.springframework.http.HttpStatusCode getStatusCode() {
            return HttpStatus.BAD_REQUEST;
        }

        @Override
        public ProblemDetail getBody() {
            return ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        }
    }
}
