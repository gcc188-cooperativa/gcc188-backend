package br.ufla.cooperativa.crud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import br.ufla.cooperativa.shared.Ator;
import br.ufla.cooperativa.shared.Papel;
import org.junit.jupiter.api.Test;

class RelatorioIntegrationTest extends IntegrationTestBase {

    Ator admin;
    Ator outroAdmin;
    Ator financeiro;
    Ator mot;
    Coop coop;
    Cli cli;

    @BeforeEach
    void fixtures() throws Exception {
        admin = novoAtor(Papel.ADMINISTRADOR);
        outroAdmin = novoAtor(Papel.ADMINISTRADOR);
        financeiro = novoAtor(Papel.FINANCEIRO);
        coop = novoCooperando(admin);
        cli = novoCliente(admin);
        mot = coop.ator();
        // contrato ativo para gerar pagamentos
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cooperado_id", coop.id());
        m.put("cliente_id", cli.id());
        m.put("descricao", "Frete");
        m.put("valor_total", 1000.00);
        m.put("modalidade", "UNICO");
        m.put("data_inicio", "2026-11-10");
        m.put("taxa_tipo", "PERCENTUAL");
        m.put("taxa_valor", 10.00);
        String rascunho = corpo(mvc.perform(como(post("/api/v1/contratos"), mot).content(json(m))).andExpect(status().isCreated()));
        long id = idDe(rascunho);
        mvc.perform(como(post("/api/v1/contratos/" + id + "/submissao"), mot)).andExpect(status().isOk());
        mvc.perform(como(post("/api/v1/contratos/" + id + "/aprovacao"), outroAdmin)).andExpect(status().isOk());
    }

    @Test
    void relatoriosBasicos() throws Exception {
        mvc.perform(como(get("/api/v1/cooperados/" + coop.id() + "/extrato"), financeiro)).andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/cooperados/" + coop.id() + "/extrato"), mot).param("data_de", "2026-11-01").param("data_ate", "2026-11-30"))
                .andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/relatorios/resumo-financeiro"), financeiro).param("data_de", "2026-11-01").param("data_ate", "2026-11-30"))
                .andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/relatorios/inadimplencia"), financeiro)).andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/painel/indicadores"), mot)).andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/painel/indicadores"), financeiro)).andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/painel/indicadores"), admin)).andExpect(status().isOk());
    }

    @Test
    void relatoriosInvalidos() throws Exception {
        mvc.perform(como(get("/api/v1/cooperados/" + coop.id() + "/extrato"), financeiro)
                .param("data_de", "2026-12-31").param("data_ate", "2026-01-01"))
                .andExpect(status().isBadRequest());
        mvc.perform(como(get("/api/v1/cooperados/999999999/extrato"), financeiro)).andExpect(status().isNotFound());
        mvc.perform(como(get("/api/v1/cooperados/999999999/extrato"), mot)).andExpect(status().isNotFound());
        mvc.perform(como(get("/api/v1/relatorios/resumo-financeiro"), financeiro)
                .param("data_de", "2026-12-31").param("data_ate", "2026-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void extratoIncluiDespesasDoCooperado() throws Exception {
        Map<String, Object> despesa = new LinkedHashMap<>();
        despesa.put("origem", "COOPERADO");
        despesa.put("categoria", "MANUTENCAO");
        despesa.put("descricao", "Pneu");
        despesa.put("valor", 25.00);
        despesa.put("data_despesa", "2026-11-10");
        despesa.put("cooperado_id", coop.id());
        mvc.perform(como(post("/api/v1/despesas"), admin).content(json(despesa)))
                .andExpect(status().isCreated());

        mvc.perform(como(get("/api/v1/cooperados/" + coop.id() + "/extrato"), financeiro))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.total_despesas").value(25.0));
        mvc.perform(como(get("/api/v1/relatorios/resumo-financeiro"), financeiro))
                .andExpect(status().isOk());
    }

    @Test
    void painelSemVinculo() throws Exception {
        Ator motoristaSemVinculo = novoAtor(Papel.MOTORISTA);
        Ator clienteSemVinculo = novoAtor(Papel.CLIENTE);
        mvc.perform(como(get("/api/v1/painel/indicadores"), motoristaSemVinculo)).andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/painel/indicadores"), clienteSemVinculo)).andExpect(status().isOk());
    }
}
