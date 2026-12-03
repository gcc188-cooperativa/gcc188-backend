package br.ufla.cooperativa.crud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufla.cooperativa.shared.Ator;
import br.ufla.cooperativa.shared.Papel;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DespesaCrudIntegrationTest extends IntegrationTestBase {

    Ator admin;
    Ator financeiro;
    Ator mot;
    Coop coop;

    @BeforeEach
    void fixtures() throws Exception {
        admin = novoAtor(Papel.ADMINISTRADOR);
        financeiro = novoAtor(Papel.FINANCEIRO);
        coop = novoCooperando(admin);
        mot = coop.ator();
    }

    @Test
    void crudDespesaCooperado() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origem", "COOPERADO");
        m.put("categoria", "COMBUSTIVEL");
        m.put("descricao", "Abastecimento");
        m.put("valor", 100.50);
        m.put("data_despesa", "2026-11-10");
        m.put("cooperado_id", coop.id());
        String criado = corpo(mvc.perform(como(post("/api/v1/despesas"), admin).content(json(m)))
                .andExpect(status().isCreated()));
        long id = idDe(criado);

        mvc.perform(como(get("/api/v1/despesas"), admin).param("origem", "COOPERADO").param("categoria", "COMBUSTIVEL")
                .param("cooperado_id", String.valueOf(coop.id())).param("data_de", "2026-11-01").param("data_ate", "2026-11-30"))
                .andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/despesas/" + id), admin)).andExpect(status().isOk());

        Map<String, Object> upd = new LinkedHashMap<>();
        upd.put("origem", "COOPERADO");
        upd.put("categoria", "MANUTENCAO");
        upd.put("descricao", "Manutencao");
        upd.put("valor", 200.00);
        upd.put("data_despesa", "2026-11-11");
        upd.put("cooperado_id", coop.id());
        upd.put("versao", 0);
        mvc.perform(como(put("/api/v1/despesas/" + id), admin).content(json(upd)))
                .andExpect(status().isOk());

        mvc.perform(como(get("/api/v1/despesas/totais"), admin).param("origem", "COOPERADO")
                .param("data_de", "2026-11-01").param("data_ate", "2026-11-30"))
                .andExpect(status().isOk());

        mvc.perform(como(delete("/api/v1/despesas/" + id), admin)).andExpect(status().isNoContent());
    }

    @Test
    void despesaCooperativa() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origem", "COOPERATIVA");
        m.put("categoria", "ADMINISTRATIVA");
        m.put("descricao", "Escritorio");
        m.put("valor", 50.00);
        m.put("data_despesa", "2026-11-10");
        mvc.perform(como(post("/api/v1/despesas"), financeiro).content(json(m)))
                .andExpect(status().isCreated());
    }

    @Test
    void motoristaCriaPropria() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origem", "COOPERADO");
        m.put("categoria", "COMBUSTIVEL");
        m.put("descricao", "Abastecimento");
        m.put("valor", 10.00);
        m.put("data_despesa", "2026-11-10");
        m.put("cooperado_id", coop.id());
        mvc.perform(como(post("/api/v1/despesas"), mot).content(json(m)))
                .andExpect(status().isCreated());
    }

    @Test
    void motoristaOutraCooperado() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origem", "COOPERADO");
        m.put("categoria", "COMBUSTIVEL");
        m.put("descricao", "Abastecimento");
        m.put("valor", 10.00);
        m.put("data_despesa", "2026-11-10");
        m.put("cooperado_id", 999999999L);
        mvc.perform(como(post("/api/v1/despesas"), mot).content(json(m)))
                .andExpect(status().isForbidden());
    }

    @Test
    void origemInvalida() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origem", "COOPERATIVA");
        m.put("categoria", "COMBUSTIVEL");
        m.put("descricao", "X");
        m.put("valor", 10.00);
        m.put("data_despesa", "2026-11-10");
        m.put("cooperado_id", coop.id());
        mvc.perform(como(post("/api/v1/despesas"), admin).content(json(m)))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void naoEncontrado() throws Exception {
        mvc.perform(como(get("/api/v1/despesas/999999999"), admin)).andExpect(status().isNotFound());
        mvc.perform(como(delete("/api/v1/despesas/999999999"), admin)).andExpect(status().isNotFound());
    }
}
