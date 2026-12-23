package br.ufla.cooperativa.clientes.service;

import br.ufla.cooperativa.clientes.persistence.Cliente;
import br.ufla.cooperativa.clientes.persistence.ClienteRepository;
import br.ufla.cooperativa.shared.*;
import br.ufla.cooperativa.usuarios.persistence.Usuario;
import br.ufla.cooperativa.usuarios.service.UsuarioService;
import br.ufla.gcc188.cooperativa.api.model.ClienteConsulta;
import br.ufla.gcc188.cooperativa.api.model.ClienteCriacao;
import br.ufla.gcc188.cooperativa.api.model.ClienteDados;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteService {
    private final ClienteRepository repo;
    private final UsuarioService usuarios;

    public ClienteService(ClienteRepository repo, UsuarioService usuarios) {
        this.repo = repo;
        this.usuarios = usuarios;
    }

    public static br.ufla.gcc188.cooperativa.api.model.Cliente paraResponse(Cliente c) {
        return new br.ufla.gcc188.cooperativa.api.model.Cliente()
                .id(c.getId()).usuarioId(c.getUsuarioId()).nome(c.getNome()).documento(c.getDocumento())
                .telefone(c.getTelefone()).emailContato(c.getEmailContato()).ativo(c.isAtivo())
                .criadoEm(Modelos.dataHora(c.getCriadoEm())).atualizadoEm(Modelos.dataHora(c.getAtualizadoEm()));
    }

    private static ClienteConsulta consultaCompleta(Cliente c) {
        return new ClienteConsulta()
                .id(c.getId()).usuarioId(c.getUsuarioId()).nome(c.getNome()).documento(c.getDocumento())
                .telefone(c.getTelefone()).emailContato(c.getEmailContato()).ativo(c.isAtivo())
                .criadoEm(Modelos.dataHora(c.getCriadoEm())).atualizadoEm(Modelos.dataHora(c.getAtualizadoEm()));
    }

    private static ClienteConsulta identificacao(Cliente c) {
        return new ClienteConsulta().id(c.getId()).nome(c.getNome()).documento(c.getDocumento());
    }

    private static ClienteConsulta conforme(Cliente c, Ator ator) {
        return ator.is(Papel.MOTORISTA) ? identificacao(c) : consultaCompleta(c);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Cliente cadastrar(ClienteCriacao r) {
        validarDocumento(r.getDocumento());
        if (repo.existsByDocumento(r.getDocumento())) throw new ConflitoException("Documento já cadastrado", "documento");
        String nome = Texto.validar(r.getNome(), "nome").trim();
        Texto.validar(r.getTelefone(), "telefone");
        Texto.validar(r.getEmailContato(), "email_contato");
        Usuario u = usuarios.criarInterno(nome, r.getUsuario().getEmail(), r.getUsuario().getSenha(), Papel.CLIENTE);
        Cliente c = new Cliente();
        c.setUsuarioId(u.getId());
        c.setNome(nome);
        c.setDocumento(r.getDocumento());
        c.setTelefone(r.getTelefone());
        c.setEmailContato(r.getEmailContato());
        return paraResponse(repo.save(c));
    }

    @Transactional(readOnly = true)
    public Page<ClienteConsulta> listar(String nome, String documento, Boolean ativo,
            Ator ator, Pageable pg) {
        Texto.validar(nome, "nome");
        Texto.validar(documento, "documento");
        List<Specification<Cliente>> f = new ArrayList<>();
        if (nome != null && !nome.isBlank())
            f.add((root, q, cb) -> cb.like(cb.lower(root.get("nome")), "%" + nome.trim().toLowerCase() + "%"));
        if (documento != null && !documento.isBlank()) f.add((root, q, cb) -> cb.equal(root.get("documento"), documento.trim()));
        if (ativo != null) f.add((root, q, cb) -> cb.equal(root.get("ativo"), ativo));
        return repo.findAll(Specs.todos(f), pg).map(c -> conforme(c, ator));
    }

    @Transactional(readOnly = true)
    public ClienteConsulta buscar(Long id, Ator ator) {
        if (ator.is(Papel.CLIENTE) && !id.equals(ator.vinculo())) throw naoEncontrado();
        return conforme(exigir(id), ator);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Cliente atualizar(Long id, ClienteDados r) {
        validarDocumento(r.getDocumento());
        Cliente c = exigir(id);
        if (repo.existsByDocumentoAndIdNot(r.getDocumento(), id)) throw new ConflitoException("Documento já cadastrado", "documento");
        c.setNome(Texto.validar(r.getNome(), "nome").trim());
        c.setDocumento(r.getDocumento());
        c.setTelefone(Texto.validar(r.getTelefone(), "telefone"));
        c.setEmailContato(Texto.validar(r.getEmailContato(), "email_contato"));
        return paraResponse(repo.saveAndFlush(c));
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Cliente alterarSituacao(Long id, boolean ativo) {
        Cliente c = exigir(id);
        c.setAtivo(ativo);
        return paraResponse(repo.saveAndFlush(c));
    }

    public Cliente exigir(Long id) {
        return repo.findById(id).orElseThrow(ClienteService::naoEncontrado);
    }

    private static NaoEncontradoException naoEncontrado() {
        return new NaoEncontradoException("Cliente não encontrado");
    }

    private static void validarDocumento(String d) {
        if (!Documentos.cpfOuCnpjValido(d))
            throw new RegraNegocioException("DOCUMENTO_INVALIDO", "documento", "CPF ou CNPJ inválido");
    }
}
