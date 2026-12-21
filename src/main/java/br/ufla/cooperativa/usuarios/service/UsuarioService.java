package br.ufla.cooperativa.usuarios.service;

import br.ufla.cooperativa.shared.*;
import br.ufla.cooperativa.usuarios.persistence.Usuario;
import br.ufla.cooperativa.usuarios.persistence.UsuarioRepository;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import br.ufla.gcc188.cooperativa.api.model.RedefinicaoSenhaRequest;
import br.ufla.gcc188.cooperativa.api.model.UsuarioAtualizacao;
import br.ufla.gcc188.cooperativa.api.model.UsuarioCriacao;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {
    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final PoliticaSenha politica;
    private final ApplicationEventPublisher publisher;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder encoder, PoliticaSenha politica,
            ApplicationEventPublisher publisher) {
        this.repo = repo;
        this.encoder = encoder;
        this.politica = politica;
        this.publisher = publisher;
    }

    public static br.ufla.gcc188.cooperativa.api.model.Usuario paraResponse(Usuario u) {
        return new br.ufla.gcc188.cooperativa.api.model.Usuario()
                .id(u.getId()).nome(u.getNome()).email(u.getEmail()).papel(u.getPapel()).ativo(u.isAtivo())
                .deveTrocarSenha(u.isDeveTrocarSenha()).versao(u.getVersao())
                .criadoEm(Modelos.dataHora(u.getCriadoEm())).atualizadoEm(Modelos.dataHora(u.getAtualizadoEm()));
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Usuario criar(UsuarioCriacao r) {
        if (r.getPapel() == Papel.MOTORISTA || r.getPapel() == Papel.CLIENTE) {
            throw new RegraNegocioException("RN14", "papel",
                    "Usuários MOTORISTA e CLIENTE são criados pelo cadastro de cooperado ou de cliente");
        }
        return paraResponse(criarInterno(r.getNome(), r.getEmail(), r.getSenha(), r.getPapel()));
    }

    /** Criação usada também pelos cadastros de cooperado e cliente (mesma transação, RN14). */
    @Transactional
    public Usuario criarInterno(String nome, String email, String senha, Papel papel) {
        politica.validar(senha, "senha");
        String n = Texto.validar(nome, "nome").trim();
        String e = Texto.validar(email, "email").trim();
        if (repo.existsByEmailIgnoreCase(e)) throw new ConflitoException("E-mail já cadastrado", "email");
        Usuario u = new Usuario();
        u.setNome(n);
        u.setEmail(e);
        u.setSenhaHash(encoder.encode(senha));
        u.setPapel(papel);
        u.setAtivo(true);
        u.setDeveTrocarSenha(true);
        return repo.save(u);
    }

    @Transactional(readOnly = true)
    public Page<br.ufla.gcc188.cooperativa.api.model.Usuario> listar(Papel papel, Boolean ativo, Pageable pg) {
        List<Specification<Usuario>> f = new ArrayList<>();
        if (papel != null) f.add((root, q, cb) -> cb.equal(root.get("papel"), papel));
        if (ativo != null) f.add((root, q, cb) -> cb.equal(root.get("ativo"), ativo));
        return repo.findAll(Specs.todos(f), pg).map(UsuarioService::paraResponse);
    }

    @Transactional(readOnly = true)
    public br.ufla.gcc188.cooperativa.api.model.Usuario buscar(Long id) {
        return paraResponse(exigir(id));
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Usuario atualizar(Long id, UsuarioAtualizacao r) {
        Usuario u = exigir(id);
        if (!r.getVersao().equals(u.getVersao())) throw new ConflitoException("Versão desatualizada", "versao");
        boolean vinculado = u.getPapel() == Papel.MOTORISTA || u.getPapel() == Papel.CLIENTE;
        boolean paraVinculado = r.getPapel() == Papel.MOTORISTA || r.getPapel() == Papel.CLIENTE;
        if ((vinculado || paraVinculado) && r.getPapel() != u.getPapel()) {
            throw new RegraNegocioException("RN14", "papel", "O papel de usuários vinculados a cooperado ou cliente não pode ser alterado");
        }
        String e = Texto.validar(r.getEmail(), "email").trim();
        if (repo.existsByEmailIgnoreCaseAndIdNot(e, id)) throw new ConflitoException("E-mail já cadastrado", "email");
        u.setNome(Texto.validar(r.getNome(), "nome").trim());
        u.setEmail(e);
        u.setPapel(r.getPapel());
        repo.saveAndFlush(u);
        return paraResponse(u);
    }

    @Transactional
    public br.ufla.gcc188.cooperativa.api.model.Usuario alterarSituacao(Long id, boolean ativo, Ator ator) {
        Usuario u = exigir(id);
        if (!ativo && id.equals(ator.id()))
            throw new RegraNegocioException("AUTO_INATIVACAO", "ativo", "Não é possível inativar o próprio usuário");
        u.setAtivo(ativo);
        repo.saveAndFlush(u);
        if (!ativo) publisher.publishEvent(new SessoesInvalidadas(id));
        return paraResponse(u);
    }

    /** Redefinição pelo administrador: senha temporária e troca obrigatória no próximo acesso (D22). */
    @Transactional
    public void redefinirSenha(Long id, String senhaTemporaria) {
        politica.validar(senhaTemporaria, "senha");
        Usuario u = exigir(id);
        u.setSenhaHash(encoder.encode(senhaTemporaria));
        u.setDeveTrocarSenha(true);
        u.setFalhasLogin(0);
        u.setBloqueadoAte(null);
        repo.saveAndFlush(u);
        publisher.publishEvent(new SessoesInvalidadas(id));
    }

    private Usuario exigir(Long id) {
        return repo.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }
}
