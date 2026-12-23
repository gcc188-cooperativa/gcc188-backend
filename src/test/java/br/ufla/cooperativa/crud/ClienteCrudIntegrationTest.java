package br.ufla.cooperativa.crud;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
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

class ClienteCrudIntegrationTest extends IntegrationTestBase {

    Ator admin;
    Ator mot;

    @BeforeEach
    void ator() throws Exception {
        admin = novoAtor(Papel.ADMINISTRADOR);
        Coop coop = novoCooperado(admin);
        mot = coop.ator();
    }

    private Map<String, Object> corpo() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", "Cliente Teste Ltda");
        m.put("documento", cnpjValido());
        m.put("usuario", Map.of("email", emailUnico(), "senha", "SenhaForte1234"));
        return m;
    }

    @Test
    void crudBasico() throws Exception {
        Map<String, Object> dados = corpo();
        String criado = corpo(mvc.perform(como(post("/api/v1/clientes"), admin).content(json(dados)))
                .andExpect(status().isCreated()));
        long id = idDe(criado);
        String documento = (String) dados.get("documento");

        mvc.perform(como(get("/api/v1/clientes"), admin).param("nome", "Cliente").param("ativo", "true"))
                .andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/clientes/" + id), admin)).andExpect(status().isOk());

        Map<String, Object> upd = new LinkedHashMap<>();
        upd.put("nome", "Cliente Atualizado");
        String cnpj = cnpjValido();
        upd.put("documento", cnpj);
        upd.put("email_contato", emailUnico());
        mvc.perform(como(put("/api/v1/clientes/" + id), admin).content(json(upd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Cliente Atualizado"));

        mvc.perform(como(patch("/api/v1/clientes/" + id + "/situacao"), admin).content(json(Map.of("ativo", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        // motorista vê apenas identificação
        mvc.perform(como(get("/api/v1/clientes/" + id), mot)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.nome").value("Cliente Atualizado"))
                .andExpect(jsonPath("$.documento").value(cnpj))
                .andExpect(jsonPath("$.usuario_id").value(nullValue()))
                .andExpect(jsonPath("$.telefone").value(nullValue()))
                .andExpect(jsonPath("$.email_contato").value(nullValue()))
                .andExpect(jsonPath("$.ativo").value(nullValue()))
                .andExpect(jsonPath("$.criado_em").value(nullValue()))
                .andExpect(jsonPath("$.atualizado_em").value(nullValue()));
        mvc.perform(como(get("/api/v1/clientes"), mot).param("documento", cnpj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value((int) id))
                .andExpect(jsonPath("$.content[0].nome").value("Cliente Atualizado"))
                .andExpect(jsonPath("$.content[0].documento").value(cnpj))
                .andExpect(jsonPath("$.content[0].usuario_id").value(nullValue()))
                .andExpect(jsonPath("$.content[0].telefone").value(nullValue()))
                .andExpect(jsonPath("$.content[0].email_contato").value(nullValue()))
                .andExpect(jsonPath("$.content[0].ativo").value(nullValue()))
                .andExpect(jsonPath("$.content[0].criado_em").value(nullValue()))
                .andExpect(jsonPath("$.content[0].atualizado_em").value(nullValue()));
        mvc.perform(como(get("/api/v1/clientes/" + id), admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario_id").value(org.hamcrest.Matchers.notNullValue()))
                .andExpect(jsonPath("$.ativo").value(false))
                .andExpect(jsonPath("$.criado_em").value(org.hamcrest.Matchers.notNullValue()));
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

    @Test
    void documentoDuplicadoValidacaoEFiltro() throws Exception {
        Map<String, Object> primeiro = corpo();
        String criado = corpo(mvc.perform(como(post("/api/v1/clientes"), admin).content(json(primeiro)))
                .andExpect(status().isCreated()));
        long id = idDe(criado);

        mvc.perform(como(get("/api/v1/clientes"), admin).param("documento", (String) primeiro.get("documento")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem((int) id)));

        Map<String, Object> duplicado = corpo();
        duplicado.put("documento", primeiro.get("documento"));
        mvc.perform(como(post("/api/v1/clientes"), admin).content(json(duplicado)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos_invalidos[*].campo", hasItem("documento")));

        Cli outro = novoCliente(admin);
        Map<String, Object> upd = new LinkedHashMap<>();
        upd.put("nome", "Outro Cliente");
        upd.put("documento", primeiro.get("documento"));
        mvc.perform(como(put("/api/v1/clientes/" + outro.id()), admin).content(json(upd)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos_invalidos[*].campo", hasItem("documento")));

        Map<String, Object> invalido = corpo();
        invalido.put("documento", "12345678901");
        mvc.perform(como(post("/api/v1/clientes"), admin).content(json(invalido)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo_regra").value("DOCUMENTO_INVALIDO"));
    }

    @Test
    void clienteSoVeOProprioCadastro() throws Exception {
        Cli a = novoCliente(admin);
        Cli b = novoCliente(admin);
        mvc.perform(como(get("/api/v1/clientes/" + a.id()), a.ator())).andExpect(status().isOk());
        mvc.perform(como(get("/api/v1/clientes/" + a.id()), b.ator())).andExpect(status().isNotFound());
    }
}
