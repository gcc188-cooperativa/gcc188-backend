package br.ufla.cooperativa;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufla.cooperativa.shared.AppProperties;
import br.ufla.gcc188.cooperativa.api.model.Papel;
import br.ufla.cooperativa.usuarios.persistence.UsuarioRepository;
import br.ufla.cooperativa.usuarios.service.AdministradorInicial;
import br.ufla.cooperativa.usuarios.service.UsuarioService;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

class ConfiguracaoTest {

    private static AppProperties props(AppProperties.Admin admin) {
        return new AppProperties(
                new AppProperties.Auth("chave-com-mais-de-trinta-e-dois-bytes-0123456789", false,
                        Duration.ofMinutes(15), Duration.ofDays(7), 12, 5, Duration.ofMinutes(15), 4),
                new AppProperties.Bootstrap(admin), "America/Sao_Paulo");
    }

    @Test
    void administradorInicial() {
        var repo = mock(UsuarioRepository.class);
        var usuarios = mock(UsuarioService.class);
        var args = new DefaultApplicationArguments();

        new AdministradorInicial(repo, usuarios, props(null)).run(args);
        verify(usuarios, never()).criarInterno(any(), any(), any(), any());

        new AdministradorInicial(repo, usuarios, props(new AppProperties.Admin("", ""))).run(args);
        verify(usuarios, never()).criarInterno(any(), any(), any(), any());

        when(repo.existsByPapel(Papel.ADMINISTRADOR)).thenReturn(true);
        new AdministradorInicial(repo, usuarios, props(new AppProperties.Admin("a@b.com", "SenhaForte1234"))).run(args);
        verify(usuarios, never()).criarInterno(any(), any(), any(), any());

        when(repo.existsByPapel(Papel.ADMINISTRADOR)).thenReturn(false);
        assertThatCode(() -> new AdministradorInicial(repo, usuarios,
                props(new AppProperties.Admin("a@b.com", "SenhaForte1234"))).run(args)).doesNotThrowAnyException();
        verify(usuarios).criarInterno(eq("Administrador"), eq("a@b.com"), eq("SenhaForte1234"), eq(Papel.ADMINISTRADOR));
    }
}
