package br.ufla.cooperativa.usuarios.web;

import br.ufla.cooperativa.shared.*;
import br.ufla.cooperativa.usuarios.service.UsuarioService;
import br.ufla.gcc188.cooperativa.api.UsuariosApi;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import br.ufla.gcc188.cooperativa.api.model.RedefinicaoSenhaRequest;
import br.ufla.gcc188.cooperativa.api.model.SituacaoRequest;
import br.ufla.gcc188.cooperativa.api.model.Usuario;
import br.ufla.gcc188.cooperativa.api.model.UsuarioAtualizacao;
import br.ufla.gcc188.cooperativa.api.model.UsuarioCriacao;
import br.ufla.gcc188.cooperativa.api.model.UsuarioPagina;
import java.net.URI;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class UsuarioController implements UsuariosApi {
    private static final Map<String, String> ORDENAVEIS =
            Map.of("id", "id", "nome", "nome", "email", "email", "papel", "papel", "criado_em", "criadoEm");
    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    private static UsuarioPagina pagina(Page<Usuario> p) {
        return new UsuarioPagina().content(p.getContent()).page(p.getNumber()).size(p.getSize())
                .totalElements(p.getTotalElements()).totalPages(p.getTotalPages());
    }

    @Override
    public ResponseEntity<Usuario> criarUsuario(UsuarioCriacao r) {
        Usuario u = service.criar(r);
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + u.getId())).body(u);
    }

    @Override
    public ResponseEntity<UsuarioPagina> listarUsuarios(Papel papel, Boolean ativo, Integer page, Integer size,
            String sort) {
        var pg = Paginacao.de(page == null ? 0 : page, size == null ? 20 : size, sort, ORDENAVEIS,
                Sort.by("nome").and(Sort.by("id")));
        return ResponseEntity.ok(pagina(service.listar(papel, ativo, pg)));
    }

    @Override
    public ResponseEntity<Usuario> obterUsuario(Long id) {
        return ResponseEntity.ok(service.buscar(id));
    }

    @Override
    public ResponseEntity<Usuario> atualizarUsuario(Long id, UsuarioAtualizacao r) {
        return ResponseEntity.ok(service.atualizar(id, r));
    }

    @Override
    public ResponseEntity<Usuario> alterarSituacaoUsuario(Long id, SituacaoRequest r) {
        return ResponseEntity.ok(service.alterarSituacao(id, r.getAtivo(), Ator.atual()));
    }

    @Override
    public ResponseEntity<Void> redefinirSenhaUsuario(Long id, RedefinicaoSenhaRequest r) {
        service.redefinirSenha(id, r.getSenhaTemporaria());
        return ResponseEntity.noContent().build();
    }
}
