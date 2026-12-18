package br.ufla.cooperativa.crud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class PagamentoIntegrationTest extends IntegrationTestBase {

    Ator admin;
    Ator outroAdmin;
    Coop coop;
    Cli cli;
    Ator mot;
    Ator financeiro;

    @BeforeEach
    void fixtures() throws Exception {
        admin = novoAtor(Papel.ADMINISTRADOR);
        outroAdmin = novoAtor(Papel.ADMINISTRADOR);
        financeiro = novoAtor(Papel.FINANCEIRO);
        coop = novoCooperando(admin);
        cli = novoCliente(admin);
        mot = coop.ator();
    }

    private Map<String, Object> corpoContrato() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cooperado_id", coop.id());
        m.put("cliente_id", cli.id());
        m.put("descricao", "Frete mensal de insumos");
        m.put("valor_total", 6000.00);
        m.put("modalidade", "MENSAL");
        m.put("num_parcelas", 3);
        m.put("dia_vencimento", 10);
        m.put("data_inicio", "2026-11-10");
        m.put("taxa_tipo", "PERCENTUAL");
        m.put("taxa_valor", 10.00);
        return m;
    }

    private long criarContratoAtivo() throws Exception {
        String rascunho = corpo(mvc.perform(como(post("/api/v1/contratos"), mot).content(json(corpoContrato())))
                .andExpect(status().isCreated()));
        long id = idDe(rascunho);
        mvc.perform(como(post("/api/v1/contratos/" + id + "/submissao"), mot)).andExpect(status().isOk());
        mvc.perform(como(post("/api/v1/contratos/" + id + "/aprovacao"), outroAdmin)).andExpect(status().isOk());
        return id;
    }

    private long pagamento(long contratoId, int idx) throws Exception {
        String jsonStr = corpo(mvc.perform(como(get("/api/v1/pagamentos").param("contrato_id", String.valueOf(contratoId)), admin))
                .andExpect(status().isOk()));
        return ((Number) JsonPath.read(jsonStr, "$.content[" + idx + "].id")).longValue();
    }

    @Test
    void listarEBaixarPagamento() throws Exception {
        long contratoId = criarContratoAtivo();
        long pagId = pagamento(contratoId, 0);
        long pagId2 = pagamento(contratoId, 1);

        mvc.perform(como(get("/api/v1/pagamentos/" + pagId), admin)).andExpect(status().isOk());

        Map<String, Object> baixa = new LinkedHashMap<>();
        baixa.put("data_baixa", "2026-11-10");
        baixa.put("observacao", "ok");
        mvc.perform(como(post("/api/v1/pagamentos/" + pagId + "/baixa"), financeiro).content(json(baixa)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAGO"));

        Map<String, Object> repasse = new LinkedHashMap<>();
        repasse.put("data_repasse", "2026-11-11");
        mvc.perform(como(post("/api/v1/pagamentos/" + pagId + "/repasse"), financeiro).content(json(repasse)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPASSADO"));

        Map<String, Object> estorno = new LinkedHashMap<>();
        estorno.put("justificativa", "erro");
        mvc.perform(como(post("/api/v1/pagamentos/" + pagId2 + "/baixa"), financeiro).content(json(baixa)))
                .andExpect(status().isOk());
        mvc.perform(como(post("/api/v1/pagamentos/" + pagId2 + "/estorno"), financeiro).content(json(estorno)))
                .andExpect(status().isOk());

        mvc.perform(como(get("/api/v1/pagamentos"), admin).param("em_atraso", "false"))
                .andExpect(status().isOk());
    }

    @Test
    void transicoesInvalidasEFiltros() throws Exception {
        long contratoId = criarContratoAtivo();
        long id = pagamento(contratoId, 0);

        Map<String, Object> baixa = new LinkedHashMap<>();
        baixa.put("data_baixa", "2026-11-10");
        mvc.perform(como(post("/api/v1/pagamentos/" + id + "/baixa"), financeiro).content(json(baixa)))
                .andExpect(status().isOk());
        // baixa duplicada
        mvc.perform(como(post("/api/v1/pagamentos/" + id + "/baixa"), financeiro).content(json(baixa)))
                .andExpect(status().isConflict());
        // repasse anterior à baixa
        Map<String, Object> repasseAntes = new LinkedHashMap<>();
        repasseAntes.put("data_repasse", "2026-11-01");
        mvc.perform(como(post("/api/v1/pagamentos/" + id + "/repasse"), financeiro).content(json(repasseAntes)))
                .andExpect(status().isUnprocessableContent());
        // estorno de pagamento já baixado é permitido; estorno de previsto não
        long outro = pagamento(contratoId, 1);
        Map<String, Object> estorno = new LinkedHashMap<>();
        estorno.put("justificativa", "x");
        mvc.perform(como(post("/api/v1/pagamentos/" + outro + "/estorno"), financeiro).content(json(estorno)))
                .andExpect(status().isConflict());

        mvc.perform(como(get("/api/v1/pagamentos"), admin)
                .param("contrato_id", String.valueOf(contratoId))
                .param("status", "PAGO")
                .param("vencimento_de", "2026-01-01")
                .param("vencimento_ate", "2027-01-01")
                .param("em_atraso", "true"))
                .andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/pagamentos/999999999"), admin)).andExpect(status().isNotFound());
        mvc.perform(como(get("/api/v1/contratos/999999999/pagamentos"), admin)).andExpect(status().isNotFound());
    }

    @Test
    void parametrosDeConsultaVaziosRetornam400ProblemJson() throws Exception {
        for (String parametro : List.of("status", "page", "size", "contrato_id", "em_atraso", "vencimento_de",
                "sort")) {
            mvc.perform(como(get("/api/v1/pagamentos").param(parametro, ""), admin))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
        // Parâmetros de texto sem restrição no contrato continuam aceitando valor vazio.
        mvc.perform(como(get("/api/v1/clientes").param("nome", ""), admin)).andExpect(status().isOk());
    }
}
