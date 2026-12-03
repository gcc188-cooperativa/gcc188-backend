package br.ufla.cooperativa.crud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufla.cooperativa.shared.Ator;
import br.ufla.cooperativa.shared.Papel;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CooperadoCrudIntegrationTest extends IntegrationTestBase {

    Ator admin;
    Ator mot;

    @BeforeEach
    void ator() throws Exception {
        admin = novoAtor(Papel.ADMINISTRADOR);
        Coop coop = novoCooperando(admin);
        mot = coop.ator();
    }

    private Map<String, Object> corpo(String email) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("matricula", "M" + UUID.randomUUID().toString().substring(0, 8));
        m.put("nome", "Motorista Teste");
        m.put("cpf", cpfValido());
        m.put("data_ingresso", "2026-01-01");
        m.put("email", email);
        m.put("senha", "SenhaForte1234");
        return m;
    }

    @Test
    void crudBasico() throws Exception {
        String email = emailUnico();
        String criado = corpo(mvc.perform(como(post("/api/v1/cooperados"), admin).content(json(corpo(email))))
                .andExpect(status().isCreated()));
        long id = idDe(criado);

        mvc.perform(como(get("/api/v1/cooperados"), admin).param("nome", "Motorista").param("ativo", "true"))
                .andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/cooperados/" + id), admin)).andExpect(status().isOk());

        Map<String, Object> upd = new LinkedHashMap<>();
        upd.put("matricula", "M" + UUID.randomUUID().toString().substring(0, 8));
        upd.put("nome", "Motorista Atualizado");
        upd.put("cpf", cpfValido());
        upd.put("telefone", "31999999999");
        upd.put("data_ingresso", "2026-01-01");
        mvc.perform(como(put("/api/v1/cooperados/" + id), admin).content(json(upd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Motorista Atualizado"));

        mvc.perform(como(patch("/api/v1/cooperados/" + id + "/situacao"), admin).content(json(Map.of("ativo", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void cpfInvalido() throws Exception {
        Map<String, Object> m = corpo(emailUnico());
        m.put("cpf", "123");
        mvc.perform(como(post("/api/v1/cooperados"), admin).content(json(m)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void naoEncontrado() throws Exception {
        mvc.perform(como(get("/api/v1/cooperados/999999999"), admin)).andExpect(status().isNotFound());
        mvc.perform(como(put("/api/v1/cooperados/999999999"), admin).content(json(corpo(emailUnico()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void credenciaisInvalidas() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("matricula", "M123");
        m.put("nome", "X");
        m.put("cpf", cpfValido());
        m.put("data_ingresso", "2026-01-01");
        mvc.perform(como(post("/api/v1/cooperados"), admin).content(json(m)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void motoristaOutroCooperado() throws Exception {
        mvc.perform(como(get("/api/v1/cooperados/999999999"), mot)).andExpect(status().isNotFound());
    }
}
