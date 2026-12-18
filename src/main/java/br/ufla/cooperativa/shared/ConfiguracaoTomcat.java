package br.ufla.cooperativa.shared;

import org.apache.catalina.core.StandardHost;
import org.apache.catalina.startup.Tomcat;
import org.springframework.boot.tomcat.TomcatWebServer;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Substitui o relatório de erro HTML do Tomcat por problem+json também nos erros anteriores ao MVC. */
@Configuration
public class ConfiguracaoTomcat {

    @Bean
    TomcatServletWebServerFactory tomcatServletWebServerFactory() {
        return new ComProblemaErrorReportValve();
    }

    /** Classe estática nomeada: o contexto de gerenciamento (porta separada) também a instancia. */
    public static class ComProblemaErrorReportValve extends TomcatServletWebServerFactory {
        @Override
        protected TomcatWebServer getTomcatWebServer(Tomcat tomcat) {
            if (tomcat.getHost() instanceof StandardHost host) {
                host.setErrorReportValveClass(ProblemaErrorReportValve.class.getName());
            }
            return super.getTomcatWebServer(tomcat);
        }
    }
}
