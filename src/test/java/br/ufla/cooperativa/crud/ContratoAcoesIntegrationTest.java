package br.ufla.cooperativa.crud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufla.cooperativa.shared.Ator;
import br.ufla.cooperativa.shared.Papel;
import java.util.LinkedHashMap;
import java.util.Map;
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
}
