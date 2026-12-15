package br.ufla.cooperativa.shared;

import br.ufla.gcc188.cooperativa.api.model.Papel;
import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** Usuário autenticado: id, papel e vínculo (id do cooperado ou do cliente). */
public record Ator(Long id, Papel papel, Long vinculo) {
    public List<GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + papel.name()));
    }

    public boolean is(Papel p) {
        return papel == p;
    }

    /** Ator autenticado na requisição atual (os controladores implementam interfaces sem parâmetro de principal). */
    public static Ator atual() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Ator a) return a;
        throw new NaoAutenticadoException("Autenticação necessária");
    }
}
