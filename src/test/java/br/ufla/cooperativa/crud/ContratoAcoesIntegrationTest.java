package br.ufla.cooperativa.crud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import java.util.LinkedHashMap;
import java.util.Map;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ContratoAcoesIntegrationTest extends IntegrationTestBase {
    Ator admin, outroAdmin, mot;
    Coop coop;
    Cli cli;

    @BeforeEach
    void f() throws Exception {
        admin = novoAtor(Papel.ADMINISTRADOR);
        outroAdmin = novoAtor(Papel.ADMINISTRADOR);
        coop = novoCooperando(admin);
        cli = novoCliente(admin);
        mot = coop.ator();
    }

    private Map<String, Object> corpo() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cooperado_id", coop.id());
        m.put("cliente_id", cli.id());
        m.put("descricao", "Frete");
        m.put("valor_total", 1000.00);
        m.put("modalidade", "UNICO");
        m.put("num_parcelas", 1);
        m.put("data_inicio", "2026-11-10");
        m.put("taxa_tipo", "PERCENTUAL");
        m.put("taxa_valor", 10.00);
        return m;
    }

    @Test
    void submeterAprovarEncerrarCancelarReprovar() throws Exception {
        // reprovar
        String r = corpo(mvc.perform(como(post("/api/v1/contratos"), mot).content(json(corpo()))).andExpect(status().isCreated()));
        long id = idDe(r);
        mvc.perform(como(post("/api/v1/contratos/" + id + "/submissao"), mot)).andExpect(status().isOk());
        Map<String, Object> rep = new LinkedHashMap<>();
        rep.put("motivo", "ajustar");
        mvc.perform(como(post("/api/v1/contratos/" + id + "/reprovacao"), outroAdmin).content(json(rep))).andExpect(status().isOk());

        // cancelar
        String r2 = corpo(mvc.perform(como(post("/api/v1/contratos"), mot).content(json(corpo()))).andExpect(status().isCreated()));
        long id2 = idDe(r2);
        mvc.perform(como(post("/api/v1/contratos/" + id2 + "/cancelamento"), admin).content(json(Map.of("motivo", "x")))).andExpect(status().isOk());

        // encerrar requires ativo
        String r3 = corpo(mvc.perform(como(post("/api/v1/contratos"), mot).content(json(corpo()))).andExpect(status().isCreated()));
        long id3 = idDe(r3);
        mvc.perform(como(post("/api/v1/contratos/" + id3 + "/submissao"), mot)).andExpect(status().isOk());
        mvc.perform(como(post("/api/v1/contratos/" + id3 + "/aprovacao"), outroAdmin)).andExpect(status().isOk());
        mvc.perform(como(post("/api/v1/contratos/" + id3 + "/encerramento"), admin))
                .andExpect(status().isConflict());
    }

    @Test
    void aprovarPeloProprioElaborador_retorna422RN12() throws Exception {
        long id = idDe(corpo(mvc.perform(como(post("/api/v1/contratos"), admin).content(json(corpo())))
                .andExpect(status().isCreated())));
        mvc.perform(como(post("/api/v1/contratos/" + id + "/submissao"), admin)).andExpect(status().isOk());
        mvc.perform(como(post("/api/v1/contratos/" + id + "/aprovacao"), admin))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo_regra").value("RN12"));
    }

    @Test
    void encerrarContratoAtivoSemPendencias_retorna200() throws Exception {
        Ator financeiro = novoAtor(Papel.FINANCEIRO);
        long id = idDe(corpo(mvc.perform(como(post("/api/v1/contratos"), mot).content(json(corpo())))
                .andExpect(status().isCreated())));
        mvc.perform(como(post("/api/v1/contratos/" + id + "/submissao"), mot)).andExpect(status().isOk());
        mvc.perform(como(post("/api/v1/contratos/" + id + "/aprovacao"), outroAdmin)).andExpect(status().isOk());
        String pagamentos = corpo(mvc.perform(como(get("/api/v1/pagamentos").param("contrato_id", String.valueOf(id)), admin))
                .andExpect(status().isOk()));
        long pagamentoId = ((Number) JsonPath.read(pagamentos, "$.content[0].id")).longValue();
        Map<String, Object> baixa = new LinkedHashMap<>();
        baixa.put("data_baixa", "2026-11-10");
        mvc.perform(como(post("/api/v1/pagamentos/" + pagamentoId + "/baixa"), financeiro).content(json(baixa)))
                .andExpect(status().isOk());
        Map<String, Object> repasse = new LinkedHashMap<>();
        repasse.put("data_repasse", "2026-11-11");
        mvc.perform(como(post("/api/v1/pagamentos/" + pagamentoId + "/repasse"), financeiro).content(json(repasse)))
                .andExpect(status().isOk());
        mvc.perform(como(post("/api/v1/contratos/" + id + "/encerramento"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENCERRADO"));
    }
}
