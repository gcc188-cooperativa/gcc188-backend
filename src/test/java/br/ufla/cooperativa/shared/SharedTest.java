package br.ufla.cooperativa.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.FilterChain;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;

class SharedTest {

    private static AppProperties props() {
        return new AppProperties(
                new AppProperties.Auth("chave-com-mais-de-trinta-e-dois-bytes-0123456789", false,
                        Duration.ofMinutes(15), Duration.ofDays(7), 12, 5, Duration.ofMinutes(15), 4),
                new AppProperties.Bootstrap(null), "America/Sao_Paulo");
    }

    @Test
    void politicaSenha() {
        PoliticaSenha p = new PoliticaSenha(props());
        assertThatCode(() -> p.validar("SenhaForte1234", "senha")).doesNotThrowAnyException();
        assertThatThrownBy(() -> p.validar(null, "senha")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> p.validar("curta", "senha")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> p.validar("a".repeat(73), "senha")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> p.validar("123456789012", "senha")).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void paginacao() {
        var permitidos = java.util.Map.of("id", "id", "nome", "nome");
        assertThat(Paginacao.de(0, 20, "nome,desc", permitidos, org.springframework.data.domain.Sort.by("id")))
                .isNotNull();
        assertThatThrownBy(() -> Paginacao.de(-1, 20, null, permitidos, org.springframework.data.domain.Sort.by("id")))
                .isInstanceOf(RequisicaoInvalidaException.class);
        assertThatThrownBy(() -> Paginacao.de(0, 101, null, permitidos, org.springframework.data.domain.Sort.by("id")))
                .isInstanceOf(RequisicaoInvalidaException.class);
        assertThatThrownBy(() -> Paginacao.de(0, 20, "x", permitidos, org.springframework.data.domain.Sort.by("id")))
                .isInstanceOf(RequisicaoInvalidaException.class);
        assertThatThrownBy(() -> Paginacao.de(0, 20, "nome,errado", permitidos, org.springframework.data.domain.Sort.by("id")))
                .isInstanceOf(RequisicaoInvalidaException.class);
        assertThatThrownBy(() -> Paginacao.de(0, 20, "", permitidos, org.springframework.data.domain.Sort.by("id")))
                .isInstanceOf(RequisicaoInvalidaException.class);
        assertThatCode(() -> Paginacao.de(Integer.MAX_VALUE / 20, 20, null, permitidos,
                org.springframework.data.domain.Sort.by("id"))).doesNotThrowAnyException();
        assertThatThrownBy(() -> Paginacao.de(120_497_528, 73, null, permitidos,
                org.springframework.data.domain.Sort.by("id"))).isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void exceptionHandler() {
        ApiExceptionHandler h = new ApiExceptionHandler();
        assertThat(h.invalida(new RequisicaoInvalidaException("x")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(h.regra(new RegraNegocioException("RN", "campo", "x")).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(h.conflito(new ConflitoException("x", "campo")).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(h.versao(new OptimisticLockingFailureException("x")).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(h.integridade(new DataIntegrityViolationException("x")).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(h.naoEncontrado(new NaoEncontradoException("x")).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(h.naoAutenticado(new NaoAutenticadoException("x")).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(h.negado(new AccessDeniedException("x")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(h.inesperado(new RuntimeException("x")).getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(h.spring(new MissingServletRequestParameterException("p", "String")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(h.spring(new HttpMediaTypeNotSupportedException("application/json")).getStatusCode())
                .isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void correlationIdFilter() throws Exception {
        CorrelationIdFilter filtro = new CorrelationIdFilter();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/teste");
        req.addHeader("X-Request-Id", "abc-123");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        filtro.doFilter(req, resp, (FilterChain) (r, s) -> {});
        assertThat(resp.getHeader("X-Request-Id")).isEqualTo("abc-123");

        MockHttpServletResponse resp2 = new MockHttpServletResponse();
        filtro.doFilter(new MockHttpServletRequest("GET", "/teste"), resp2, (FilterChain) (r, s) -> {});
        assertThat(resp2.getHeader("X-Request-Id")).isNotBlank();
    }

    @Test
    void problemaHttp() throws Exception {
        MockHttpServletResponse resp = new MockHttpServletResponse();
        ProblemaHttp.escrever(resp, 401, "T\t\"\\", "d\n\r\tx", "R1");
        assertThat(resp.getStatus()).isEqualTo(401);
        assertThat(resp.getContentType()).contains("application/problem+json");
        assertThat(resp.getContentAsString()).contains("codigo_regra");
    }
}
