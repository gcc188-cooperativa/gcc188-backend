package br.ufla.cooperativa.crud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import jakarta.servlet.http.Cookie;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AuthIntegrationTest extends IntegrationTestBase {

    Ator admin;
    String emailAdmin;
    String senha = "SenhaForte1234";

    @BeforeEach
    void ator() {
        admin = novoAtor(Papel.ADMINISTRADOR);
        emailAdmin = usuarios.findById(admin.id()).orElseThrow().getEmail();
    }

    @Test
    void loginWrongPassword() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("email", emailAdmin);
        m.put("senha", "errada");
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(m)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginSuccessAndMe() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("email", emailAdmin);
        m.put("senha", senha);
        var res = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(m)))
                .andExpect(status().isOk()).andReturn();
        Cookie refresh = res.getResponse().getCookie("REFRESH_TOKEN");
        // refresh
        mvc.perform(post("/api/v1/auth/refresh").cookie(refresh))
                .andExpect(status().isOk());
        // me
        mvc.perform(como(get("/api/v1/auth/me"), admin)).andExpect(status().isOk());
    }

    @Test
    void alterarSenhaWrongCurrent() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("senha_atual", "errada");
        m.put("nova_senha", "NovaSenhaForte1234");
        mvc.perform(como(post("/api/v1/auth/alterar-senha"), admin).content(json(m)))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void alterarSenhaRepeated() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("senha_atual", senha);
        m.put("nova_senha", senha);
        mvc.perform(como(post("/api/v1/auth/alterar-senha"), admin).content(json(m)))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void alterarSenhaSuccess() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("senha_atual", senha);
        m.put("nova_senha", "NovaSenhaForte1234");
        mvc.perform(como(post("/api/v1/auth/alterar-senha"), admin).content(json(m)))
                .andExpect(status().isNoContent());
        mvc.perform(como(post("/api/v1/auth/logout"), admin)).andExpect(status().isNoContent());
    }

    @Test
    void refreshInvalid() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    void meForMotoristaAndCliente() throws Exception {
        // create cooperado
        Coop c = novoCooperando(admin);
        Ator mot = c.ator();
        mvc.perform(como(get("/api/v1/auth/me"), mot)).andExpect(status().isOk());
        // cliente
        Cli cl = novoCliente(admin);
        Ator cliAtor = cl.ator();
        mvc.perform(como(get("/api/v1/auth/me"), cliAtor)).andExpect(status().isOk());
    }

    @Test
    void loginEmailInexistenteRetorna401() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("email", "nao-existe-" + emailUnico());
        m.put("senha", "qualquer-senha");
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(m)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginBloqueiaAposCincoFalhas() throws Exception {
        Ator alvo = novoAtor(Papel.ADMINISTRADOR);
        String email = usuarios.findById(alvo.id()).orElseThrow().getEmail();
        Map<String, Object> errada = new LinkedHashMap<>();
        errada.put("email", email);
        errada.put("senha", "senha-errada");
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(errada)))
                    .andExpect(status().isUnauthorized());
        }
        Map<String, Object> correta = new LinkedHashMap<>();
        correta.put("email", email);
        correta.put("senha", senha);
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(correta)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshReutilizadoRevogaFamilia() throws Exception {
        Map<String, Object> cred = new LinkedHashMap<>();
        cred.put("email", emailAdmin);
        cred.put("senha", senha);
        var login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(cred)))
                .andExpect(status().isOk()).andReturn();
        Cookie refresh = login.getResponse().getCookie("REFRESH_TOKEN");
        mvc.perform(post("/api/v1/auth/refresh").cookie(refresh)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/refresh").cookie(refresh)).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshCookieSemNomeValidoRetorna401() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("OUTRO", "x"))).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshUsuarioInativoRevogaSessoes() throws Exception {
        Ator alvo = novoAtor(Papel.ADMINISTRADOR);
        var usuario = usuarios.findById(alvo.id()).orElseThrow();
        Map<String, Object> cred = new LinkedHashMap<>();
        cred.put("email", usuario.getEmail());
        cred.put("senha", senha);
        var login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(cred)))
                .andExpect(status().isOk()).andReturn();
        Cookie refresh = login.getResponse().getCookie("REFRESH_TOKEN");
        usuario.setAtivo(false);
        usuarios.save(usuario);
        mvc.perform(post("/api/v1/auth/refresh").cookie(refresh)).andExpect(status().isUnauthorized());
    }
}
