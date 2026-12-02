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

class ClienteCrudIntegrationTest extends IntegrationTestBase {

    Ator admin;
    Ator mot;

    @BeforeEach
    void ator() throws Exception {
        admin = novoAtor(Papel.ADMINISTRADOR);
        Coop coop = novoCooperando(admin);
        mot = coop.ator();
    }

    private Map<String, Object> corpo() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", "Cliente Teste Ltda");
        m.put("documento", cnpjValido());
        m.put("email", emailUnico());
        m.put("senha", "SenhaForte1234");
        return m;
    }

    @Test
    void crudBasico() throws Exception {
        String criado = corpo(mvc.perform(como(post("/api/v1/clientes"), admin).content(json(corpo())))
                .andExpect(status().isCreated()));
        long id = idDe(criado);

        mvc.perform(como(get("/api/v1/clientes"), admin).param("nome", "Cliente").param("ativo", "true"))
                .andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/clientes/" + id), admin)).andExpect(status().isOk());

        Map<String, Object> upd = new LinkedHashMap<>();
        upd.put("nome", "Cliente Atualizado");
        upd.put("documento", cnpjValido());
        upd.put("email_contato", emailUnico());
        mvc.perform(como(put("/api/v1/clientes/" + id), admin).content(json(upd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Cliente Atualizado"));

        mvc.perform(como(patch("/api/v1/clientes/" + id + "/situacao"), admin).content(json(Map.of("ativo", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        // motorista vê apenas identificação
        mvc.perform(como(get("/api/v1/clientes/" + id), mot)).andExpect(status().isOk());
    }

    @Test
    void documentoInvalido() throws Exception {
        Map<String, Object> m = corpo();
        m.put("documento", "123");
        mvc.perform(como(post("/api/v1/clientes"), admin).content(json(m)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void naoEncontrado() throws Exception {
        mvc.perform(como(get("/api/v1/clientes/999999999"), admin)).andExpect(status().isNotFound());
        mvc.perform(como(put("/api/v1/clientes/999999999"), admin).content(json(corpo())))
                .andExpect(status().isNotFound());
    }

    @Test
    void credenciaisInvalidas() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", "X");
        m.put("documento", cnpjValido());
        mvc.perform(como(post("/api/v1/clientes"), admin).content(json(m)))
                .andExpect(status().isBadRequest());
    }
}
