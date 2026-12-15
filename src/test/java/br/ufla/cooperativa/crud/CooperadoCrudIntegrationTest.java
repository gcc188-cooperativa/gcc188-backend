package br.ufla.cooperativa.crud;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufla.cooperativa.shared.Ator;
import br.ufla.gcc188.cooperativa.api.model.Papel;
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
        m.put("usuario", Map.of("email", email, "senha", "SenhaForte1234"));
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

    @Test
    void matriculaECpfDuplicadosEFiltroPorMatricula() throws Exception {
        String emailA = emailUnico();
        Map<String, Object> corpoA = corpo(emailA);
        String criadoA = corpo(mvc.perform(como(post("/api/v1/cooperados"), admin).content(json(corpoA)))
                .andExpect(status().isCreated()));
        long idA = idDe(criadoA);
        String matriculaA = com.jayway.jsonpath.JsonPath.read(criadoA, "$.matricula");
        String cpfA = (String) corpoA.get("cpf");

        mvc.perform(como(get("/api/v1/cooperados"), admin).param("matricula", matriculaA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem((int) idA)));

        Map<String, Object> dupMatricula = corpo(emailUnico());
        dupMatricula.put("matricula", matriculaA);
        mvc.perform(como(post("/api/v1/cooperados"), admin).content(json(dupMatricula)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos_invalidos[*].campo", hasItem("matricula")));

        Map<String, Object> corpoB = corpo(emailUnico());
        String criadoB = corpo(mvc.perform(como(post("/api/v1/cooperados"), admin).content(json(corpoB)))
                .andExpect(status().isCreated()));
        String matriculaB = com.jayway.jsonpath.JsonPath.read(criadoB, "$.matricula");
        String cpfB = (String) corpoB.get("cpf");

        Map<String, Object> updMatricula = new LinkedHashMap<>();
        updMatricula.put("matricula", matriculaB);
        updMatricula.put("nome", "Outro Nome");
        updMatricula.put("cpf", cpfA);
        updMatricula.put("data_ingresso", "2026-01-01");
        mvc.perform(como(put("/api/v1/cooperados/" + idA), admin).content(json(updMatricula)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos_invalidos[*].campo", hasItem("matricula")));

        Map<String, Object> updCpf = new LinkedHashMap<>();
        updCpf.put("matricula", matriculaA);
        updCpf.put("nome", "Outro Nome");
        updCpf.put("cpf", cpfB);
        updCpf.put("data_ingresso", "2026-01-01");
        mvc.perform(como(put("/api/v1/cooperados/" + idA), admin).content(json(updCpf)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos_invalidos[*].campo", hasItem("cpf")));
    }

    @Test
    void cpfComOnzeDigitosInvalido_retorna422() throws Exception {
        Map<String, Object> m = corpo(emailUnico());
        m.put("cpf", "12345678901");
        mvc.perform(como(post("/api/v1/cooperados"), admin).content(json(m)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo_regra").value("DOCUMENTO_INVALIDO"));
    }
}
