package br.ufla.cooperativa.auth.web;

import br.ufla.cooperativa.auth.service.AuthService;
import br.ufla.cooperativa.auth.service.AuthService.Sessao;
import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.AutenticacaoApi;
import br.ufla.gcc188.cooperativa.api.model.AlterarSenhaRequest;
import br.ufla.gcc188.cooperativa.api.model.LoginRequest;
import br.ufla.gcc188.cooperativa.api.model.SessaoUsuario;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@RestController
@RequestMapping("/api/v1")
public class AuthController implements AutenticacaoApi {
    private final AuthService service;
    private final CookiesDeSessao cookies;

    public AuthController(AuthService service, CookiesDeSessao cookies) {
        this.service = service;
        this.cookies = cookies;
    }

    @Override
    public ResponseEntity<Void> alterarSenha(AlterarSenhaRequest r) {
        Sessao s = service.alterarSenha(Ator.atual(), r.getSenhaAtual(), r.getNovaSenha());
        cookies.emitir(resposta(), s);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> encerrarSessao() {
        service.sair(Ator.atual().id());
        cookies.limpar(resposta());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<SessaoUsuario> login(LoginRequest r) {
        Sessao s = service.login(r.getEmail(), r.getSenha());
        cookies.emitir(resposta(), s);
        return ResponseEntity.ok(s.usuario());
    }

    @Override
    public ResponseEntity<SessaoUsuario> obterSessao() {
        return ResponseEntity.ok(service.me(Ator.atual()));
    }

    @Override
    public ResponseEntity<SessaoUsuario> renovarSessao() {
        try {
            Sessao s = service.renovar(lerCookie(CookiesDeSessao.REFRESH));
            cookies.emitir(resposta(), s);
            return ResponseEntity.ok(s.usuario());
        } catch (RuntimeException e) {
            cookies.limpar(resposta());
            throw e;
        }
    }

    private static HttpServletRequest requisicao() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    }

    private static HttpServletResponse resposta() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getResponse();
    }

    private static String lerCookie(String nome) {
        Cookie[] cs = requisicao().getCookies();
        if (cs == null) return null;
        for (Cookie c : cs) if (nome.equals(c.getName()) && !c.getValue().isBlank()) return c.getValue();
        return null;
    }
}
