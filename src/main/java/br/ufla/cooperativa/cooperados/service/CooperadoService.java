package br.ufla.cooperativa.cooperados.service;

import br.ufla.cooperativa.cooperados.persistence.Cooperado;
import br.ufla.cooperativa.cooperados.persistence.CooperadoRepository;
import br.ufla.cooperativa.shared.*;
import br.ufla.cooperativa.usuarios.persistence.Usuario;
import br.ufla.cooperativa.usuarios.service.UsuarioService;
import br.ufla.gcc188.cooperativa.api.model.CooperadoCriacao;
import br.ufla.gcc188.cooperativa.api.model.CooperadoDados;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CooperadoService {
    private final CooperadoRepository repo;
    private final UsuarioService usuarios;

    public CooperadoService(CooperadoRepository repo, UsuarioService usuarios) {
        this.repo = repo;
        this.usuarios = usuarios;
    }

    public static br.ufla.gcc188.cooperativa.api.model.Cooperado paraResponse(Cooperado c) {
        return new br.ufla.gcc188.cooperativa.api.model.Cooperado()
                .id(c.getId()).usuarioId(c.getUsuarioId()).matricula(c.getMatricula()).nome(c.getNome())
                .cpf(c.getCpf()).telefone(c.getTelefone()).dataIngresso(c.getDataIngresso()).ativo(c.isAtivo())
                .criadoEm(Modelos.dataHora(c.getCriadoEm())).atualizadoEm(Modelos.dataHora(c.getAtualizadoEm()));
    }

    /** RF-COO-01: cooperado e usuário MOTORISTA em uma única transação (RN14, RNF-05). */
    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Cooperado cadastrar(CooperadoCriacao r) {
        validarCpf(r.getCpf());
        Texto.validar(r.getMatricula(), "matricula");
        Texto.validar(r.getNome(), "nome");
        Texto.validar(r.getTelefone(), "telefone");
        if (repo.existsByMatricula(r.getMatricula())) throw new ConflitoException("Matrícula já cadastrada", "matricula");
        if (repo.existsByCpf(r.getCpf())) throw new ConflitoException("CPF já cadastrado", "cpf");
        Usuario u = usuarios.criarInterno(r.getNome(), r.getUsuario().getEmail(), r.getUsuario().getSenha(), Papel.MOTORISTA);
        Cooperado c = new Cooperado();
        c.setUsuarioId(u.getId());
        c.setMatricula(r.getMatricula().trim());
        c.setNome(r.getNome().trim());
        c.setCpf(r.getCpf());
        c.setTelefone(r.getTelefone());
        c.setDataIngresso(r.getDataIngresso());
        return paraResponse(repo.save(c));
    }

    @Transactional(readOnly = true)
    public Page<br.ufla.gcc188.cooperativa.api.model.Cooperado> listar(String nome, String matricula, Boolean ativo,
            Pageable pg) {
        Texto.validar(nome, "nome");
        Texto.validar(matricula, "matricula");
        List<Specification<Cooperado>> f = new ArrayList<>();
        if (nome != null && !nome.isBlank())
            f.add((root, q, cb) -> cb.like(cb.lower(root.get("nome")), "%" + nome.trim().toLowerCase() + "%"));
        if (matricula != null && !matricula.isBlank()) f.add((root, q, cb) -> cb.equal(root.get("matricula"), matricula.trim()));
        if (ativo != null) f.add((root, q, cb) -> cb.equal(root.get("ativo"), ativo));
        return repo.findAll(Specs.todos(f), pg).map(CooperadoService::paraResponse);
    }

    @Transactional(readOnly = true)
    public br.ufla.gcc188.cooperativa.api.model.Cooperado buscar(Long id, Ator ator) {
        if (ator.is(Papel.MOTORISTA) && !id.equals(ator.vinculo())) throw naoEncontrado();
        return paraResponse(exigir(id));
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Cooperado atualizar(Long id, CooperadoDados r) {
        validarCpf(r.getCpf());
        Cooperado c = exigir(id);
        if (repo.existsByMatriculaAndIdNot(r.getMatricula(), id)) throw new ConflitoException("Matrícula já cadastrada", "matricula");
        if (repo.existsByCpfAndIdNot(r.getCpf(), id)) throw new ConflitoException("CPF já cadastrado", "cpf");
        c.setMatricula(Texto.validar(r.getMatricula(), "matricula").trim());
        c.setNome(Texto.validar(r.getNome(), "nome").trim());
        c.setCpf(r.getCpf());
        c.setTelefone(Texto.validar(r.getTelefone(), "telefone"));
        c.setDataIngresso(r.getDataIngresso());
        return paraResponse(repo.saveAndFlush(c));
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Cooperado alterarSituacao(Long id, boolean ativo) {
        Cooperado c = exigir(id);
        c.setAtivo(ativo);
        return paraResponse(repo.saveAndFlush(c));
    }

    public Cooperado exigir(Long id) {
        return repo.findById(id).orElseThrow(CooperadoService::naoEncontrado);
    }

    private static NaoEncontradoException naoEncontrado() {
        return new NaoEncontradoException("Cooperado não encontrado");
    }

    private static void validarCpf(String cpf) {
        if (!Documentos.cpfValido(cpf)) throw new RegraNegocioException("DOCUMENTO_INVALIDO", "cpf", "CPF inválido");
    }
}
