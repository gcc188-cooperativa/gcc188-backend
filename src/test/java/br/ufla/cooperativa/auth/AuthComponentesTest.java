package br.ufla.cooperativa.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.ufla.cooperativa.auth.security.JwtAuthFilter;
import br.ufla.cooperativa.auth.service.JwtService;
import br.ufla.cooperativa.shared.AppProperties;
import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import br.ufla.cooperativa.usuarios.persistence.Usuario;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class AuthComponentesTest {

    private static final String SEGREDO = "chave-com-mais-de-trinta-e-dois-bytes-0123456789";
    private static final Instant AGORA = Instant.parse("2026-01-01T00:00:00Z");

    private static AppProperties props(String segredo) {
        return new AppProperties(
                new AppProperties.Auth(segredo, false, Duration.ofMinutes(15), Duration.ofDays(7), 12, 5,
                        Duration.ofMinutes(15), 4),
                new AppProperties.Bootstrap(null), "America/Sao_Paulo");
    }

    private static JwtService jwt(Instant agora, String segredo) {
        return new JwtService(props(segredo), Clock.fixed(agora, ZoneOffset.UTC));
    }

    private static Usuario usuario(Long id, boolean trocarSenha) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setPapel(Papel.ADMINISTRADOR);
        u.setDeveTrocarSenha(trocarSenha);
        return u;
    }

    @AfterEach
    void limpar() {
        MDC.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void jwtValidaCicloCompletoEVinculo() {
        JwtService service = jwt(AGORA, SEGREDO);
        String comVinculo = service.gerar(usuario(10L, true), 7L);
        var claims = service.validar(comVinculo).orElseThrow();
        assertThat(claims.ator()).isEqualTo(new Ator(10L, Papel.ADMINISTRADOR, 7L));
        assertThat(claims.trocarSenha()).isTrue();

        String semVinculo = service.gerar(usuario(11L, false), null);
        var claimsSemVinculo = service.validar(semVinculo).orElseThrow();
        assertThat(claimsSemVinculo.ator().vinculo()).isNull();
        assertThat(claimsSemVinculo.trocarSenha()).isFalse();
    }

    @Test
    void jwtRejeitaSegredoInvalidoAssinaturaAlgoritmoExpiracaoEClaims() throws Exception {
        assertThatThrownBy(() -> jwt(AGORA, null)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> jwt(AGORA, "curto")).isInstanceOf(IllegalStateException.class);

        JwtService service = jwt(AGORA, SEGREDO);
        String token = service.gerar(usuario(1L, false), null);
        assertThat(jwt(AGORA, "outra-chave-com-mais-de-trinta-e-dois-bytes-123456").validar(token)).isEmpty();
        assertThat(service.validar("token-invalido")).isEmpty();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("1")
                .claim("papel", "ADMINISTRADOR")
                .expirationTime(Date.from(AGORA.plusSeconds(60)))
                .build();
        SignedJWT outroAlgoritmo = new SignedJWT(new JWSHeader(JWSAlgorithm.HS384), claims);
        outroAlgoritmo.sign(new MACSigner(SEGREDO));
        assertThat(service.validar(outroAlgoritmo.serialize())).isEmpty();

        SignedJWT semExpiracao = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder().subject("1").claim("papel", "ADMINISTRADOR").build());
        semExpiracao.sign(new MACSigner(SEGREDO));
        assertThat(service.validar(semExpiracao.serialize())).isEmpty();

        assertThat(jwt(AGORA.plus(Duration.ofHours(1)), SEGREDO).validar(token)).isEmpty();

        SignedJWT assuntoInvalido = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
                .subject("x").claim("papel", "ADMINISTRADOR")
                .expirationTime(Date.from(AGORA.plusSeconds(60))).build());
        assuntoInvalido.sign(new MACSigner(SEGREDO));
        assertThat(service.validar(assuntoInvalido.serialize())).isEmpty();

        SignedJWT papelInvalido = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
                .subject("1").claim("papel", "INVALIDO")
                .expirationTime(Date.from(AGORA.plusSeconds(60))).build());
        papelInvalido.sign(new MACSigner(SEGREDO));
        assertThat(service.validar(papelInvalido.serialize())).isEmpty();
    }

    @Test
    void filtroAutenticaEBloqueiaTrocaPendente() throws Exception {
        JwtService jwt = mock(JwtService.class);
        JwtAuthFilter filtro = new JwtAuthFilter(jwt);
        Ator ator = new Ator(1L, Papel.ADMINISTRADOR, null);

        AtomicBoolean passou = new AtomicBoolean();
        MockHttpServletRequest semCookie = new MockHttpServletRequest("GET", "/api/v1/contratos");
        filtro.doFilter(semCookie, new MockHttpServletResponse(), (req, resp) -> passou.set(true));
        assertThat(passou).isTrue();

        passou.set(false);
        MockHttpServletRequest cookiesIrrelevantes = new MockHttpServletRequest("GET", "/api/v1/contratos");
        cookiesIrrelevantes.setCookies(new Cookie("OUTRO", "x"), new Cookie("ACCESS_TOKEN", " "));
        filtro.doFilter(cookiesIrrelevantes, new MockHttpServletResponse(), (req, resp) -> passou.set(true));
        assertThat(passou).isTrue();

        passou.set(false);
        MockHttpServletRequest invalido = new MockHttpServletRequest("GET", "/api/v1/contratos");
        invalido.setCookies(new Cookie("ACCESS_TOKEN", "x"));
        when(jwt.validar("x")).thenReturn(Optional.empty());
        filtro.doFilter(invalido, new MockHttpServletResponse(), (req, resp) -> passou.set(true));
        assertThat(passou).isTrue();

        passou.set(false);
        MockHttpServletRequest valido = new MockHttpServletRequest("GET", "/api/v1/contratos");
        valido.setCookies(new Cookie("ACCESS_TOKEN", "x"));
        when(jwt.validar("x")).thenReturn(Optional.of(new JwtService.Claims(ator, false)));
        filtro.doFilter(valido, new MockHttpServletResponse(), (req, resp) -> passou.set(true));
        assertThat(passou).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo(ator);
        assertThat(MDC.get("usuario_id")).isEqualTo("1");

        passou.set(false);
        MockHttpServletRequest trocaPendente = new MockHttpServletRequest("GET", "/api/v1/contratos");
        trocaPendente.setCookies(new Cookie("ACCESS_TOKEN", "x"));
        when(jwt.validar("x")).thenReturn(Optional.of(new JwtService.Claims(ator, true)));
        MockHttpServletResponse bloqueado = new MockHttpServletResponse();
        filtro.doFilter(trocaPendente, bloqueado, (req, resp) -> passou.set(true));
        assertThat(passou).isFalse();
        assertThat(bloqueado.getStatus()).isEqualTo(403);
        assertThat(bloqueado.getContentAsString()).contains("SENHA_TEMPORARIA");

        passou.set(false);
        MockHttpServletRequest permitido = new MockHttpServletRequest("GET", "/api/v1/auth/me");
        permitido.setCookies(new Cookie("ACCESS_TOKEN", "x"));
        filtro.doFilter(permitido, new MockHttpServletResponse(), (req, resp) -> passou.set(true));
        assertThat(passou).isTrue();
    }
}
