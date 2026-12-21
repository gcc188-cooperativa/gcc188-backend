package br.ufla.cooperativa.crud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class DespesaCrudIntegrationTest extends IntegrationTestBase {

    Ator admin;
    Ator financeiro;
    Ator mot;
    Coop coop;

    @BeforeEach
    void fixtures() throws Exception {
        admin = novoAtor(Papel.ADMINISTRADOR);
        financeiro = novoAtor(Papel.FINANCEIRO);
        coop = novoCooperado(admin);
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
        mvc.perform(como(put("/api/v1/despesas/999999999"), admin).content(json(despesa(Map.of("versao", 0)))))
                .andExpect(status().isNotFound());
        mvc.perform(como(delete("/api/v1/despesas/999999999"), admin)).andExpect(status().isNotFound());
    }

    private Map<String, Object> despesa(Map<String, Object> extra) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origem", "COOPERADO");
        m.put("categoria", "COMBUSTIVEL");
        m.put("descricao", "Abastecimento");
        m.put("valor", 10.00);
        m.put("data_despesa", "2026-11-10");
        m.putAll(extra);
        return m;
    }

    private long criarContrato(Coop c, Cli cl) throws Exception {
        Cli cliente = cl != null ? cl : novoCliente(admin);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cooperado_id", c.id());
        m.put("cliente_id", cliente.id());
        m.put("descricao", "Frete");
        m.put("valor_total", 1000.00);
        m.put("modalidade", "UNICO");
        m.put("num_parcelas", 1);
        m.put("data_inicio", "2026-11-10");
        m.put("taxa_tipo", "PERCENTUAL");
        m.put("taxa_valor", 10.00);
        return idDe(corpo(mvc.perform(como(post("/api/v1/contratos"), admin).content(json(m)))
                .andExpect(status().isCreated())));
    }

    @Test
    void despesaComContratoDoCooperadoEVersaoDesatualizada() throws Exception {
        long contratoId = criarContrato(coop, null);
        Map<String, Object> m = despesa(Map.of("cooperado_id", coop.id(), "contrato_id", contratoId));
        long id = idDe(corpo(mvc.perform(como(post("/api/v1/despesas"), admin).content(json(m)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contrato_id").value(contratoId))));
        Map<String, Object> upd = new LinkedHashMap<>(m);
        upd.put("versao", 99);
        mvc.perform(como(put("/api/v1/despesas/" + id), admin).content(json(upd)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos_invalidos[*].campo", org.hamcrest.Matchers.hasItem("versao")));
    }

    @Test
    void validacoesRn08EContratoDeOutroCooperado() throws Exception {
        mvc.perform(como(post("/api/v1/despesas"), admin).content(json(despesa(Map.of(
                "origem", "COOPERATIVA", "contrato_id", 999L)))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo_regra").value("RN08"));
        mvc.perform(como(post("/api/v1/despesas"), admin).content(json(despesa(Map.of()))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo_regra").value("RN08"));
        mvc.perform(como(post("/api/v1/despesas"), admin).content(json(despesa(Map.of(
                "cooperado_id", 999999999L)))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo_regra").value("RN08"));
        mvc.perform(como(post("/api/v1/despesas"), admin).content(json(despesa(Map.of(
                "cooperado_id", coop.id(), "contrato_id", 999999999L)))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo_regra").value("RN08"));

        Coop outro = novoCooperado(admin);
        long contratoOutro = criarContrato(outro, null);
        mvc.perform(como(post("/api/v1/despesas"), admin).content(json(despesa(Map.of(
                "cooperado_id", coop.id(), "contrato_id", contratoOutro)))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo_regra").value("RN08"));
    }

    @Test
    void descricaoComCaractereNulo_retorna400() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origem", "COOPERATIVA");
        m.put("categoria", "OUTROS");
        m.put("descricao", "00\\u000000");
        m.put("valor", new BigDecimal("0.01"));
        m.put("data_despesa", "2026-12-20");
        mvc.perform(como(post("/api/v1/despesas"), admin).content(json(m)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.campos_invalidos[*].campo", org.hamcrest.Matchers.hasItem("descricao")));
    }

    @Test
    void valorAcimaDoLimiteOuComMaisDeDuasCasas_retorna400() throws Exception {
        mvc.perform(como(post("/api/v1/despesas"), admin)
                .content(json(despesa(Map.of("origem", "COOPERATIVA",
                        "valor", new BigDecimal("10000000000.00"))))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos_invalidos[*].campo", org.hamcrest.Matchers.hasItem("valor")));
        mvc.perform(como(post("/api/v1/despesas"), admin)
                .content(json(despesa(Map.of("origem", "COOPERATIVA",
                        "valor", new BigDecimal("10.005"))))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos_invalidos[*].campo", org.hamcrest.Matchers.hasItem("valor")));
    }

    @Test
    void motoristaNaoLancaDespesaDaCooperativa() throws Exception {
        mvc.perform(como(post("/api/v1/despesas"), mot).content(json(despesa(Map.of(
                "origem", "COOPERATIVA")))))
                .andExpect(status().isForbidden());
    }

    @Test
    void motoristaNaoAtualizaDespesaDeOutroCooperadoNemMudaOProprioVinculo() throws Exception {
        Coop outro = novoCooperado(admin);
        long idOutro = idDe(corpo(mvc.perform(como(post("/api/v1/despesas"), admin)
                .content(json(despesa(Map.of("cooperado_id", outro.id())))))
                .andExpect(status().isCreated())));
        Map<String, Object> deOutro = new LinkedHashMap<>(despesa(Map.of("cooperado_id", outro.id())));
        deOutro.put("versao", 0);
        mvc.perform(como(put("/api/v1/despesas/" + idOutro), mot).content(json(deOutro)))
                .andExpect(status().isNotFound());

        long idProprio = idDe(corpo(mvc.perform(como(post("/api/v1/despesas"), mot)
                .content(json(despesa(Map.of("cooperado_id", coop.id())))))
                .andExpect(status().isCreated())));
        Map<String, Object> proprio = new LinkedHashMap<>(despesa(Map.of("cooperado_id", outro.id())));
        proprio.put("versao", 0);
        mvc.perform(como(put("/api/v1/despesas/" + idProprio), mot).content(json(proprio)))
                .andExpect(status().isForbidden());
    }
}
