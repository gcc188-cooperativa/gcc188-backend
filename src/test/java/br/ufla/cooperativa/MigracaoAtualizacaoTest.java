package br.ufla.cooperativa;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * CA-14: aplica as migrações da última tag e, em seguida, as migrações atuais sobre o mesmo banco;
 * o contexto sobe com {@code ddl-auto=validate}, provando que o esquema atualizado casa com as entidades.
 *
 * <p>O CI extrai {@code src/main/resources/db/migration} da última tag para um diretório e define
 * {@code MIGRACOES_TAG_DIR}. Sem a variável (execução local comum), o teste é ignorado.
 */
class MigracaoAtualizacaoTest {

    @Test
    void aplicaMigracoesDaTagAnteriorEDepoisAsAtuais() {
        String dirTag = System.getenv("MIGRACOES_TAG_DIR");
        Assumptions.assumeTrue(dirTag != null && !dirTag.isBlank(),
                "defina MIGRACOES_TAG_DIR com as migrações da última tag");

        try (PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine")) {
            pg.start();

            Flyway.configure()
                    .dataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword())
                    .locations("filesystem:" + dirTag)
                    .load()
                    .migrate();

            Flyway.configure()
                    .dataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword())
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();

            String[] args = {
                "--spring.datasource.url=" + pg.getJdbcUrl(),
                "--spring.datasource.username=" + pg.getUsername(),
                "--spring.datasource.password=" + pg.getPassword(),
                "--spring.flyway.enabled=false",
                "--spring.jpa.hibernate.ddl-auto=validate",
                "--server.port=0",
                "--management.server.port=0"
            };

            try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(CooperativaApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .profiles("test")
                    .run(args)) {
                assertThat(ctx.isActive()).isTrue();
            }
        }
    }
}
