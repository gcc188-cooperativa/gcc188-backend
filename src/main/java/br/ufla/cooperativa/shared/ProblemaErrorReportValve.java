package br.ufla.cooperativa.shared;

import java.io.IOException;
import java.io.PrintWriter;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ErrorReportValve;
import org.springframework.http.HttpStatus;

/**
 * Erros gerados pelo contêiner antes do MVC — URI ou cabeçalho grande, alvo inválido — também respondem
 * {@code application/problem+json} (RFC 9457), como o contrato exige. O valve padrão do Tomcat escreve HTML,
 * o que quebra a conformidade de conteúdo (ST105) no Schemathesis.
 */
public class ProblemaErrorReportValve extends ErrorReportValve {

    @Override
    protected void report(Request request, Response response, Throwable throwable) {
        int status = response.getStatus();
        if (status < 400 || response.getContentWritten() > 0 || !response.setErrorReported()) {
            return;
        }
        try {
            boolean rejeitada = status == 400 || status == 413 || status == 414 || status == 431;
            String titulo = switch (status) {
                case 400 -> "Requisição inválida";
                case 404 -> "Não encontrado";
                case 405 -> "Método não permitido";
                case 413 -> "Conteúdo muito grande";
                case 414 -> "URI muito longa";
                case 431 -> "Cabeçalhos muito grandes";
                default -> {
                    HttpStatus http = HttpStatus.resolve(status);
                    yield http != null ? http.getReasonPhrase() : "Erro";
                }
            };
            String detalhe = rejeitada
                    ? "A requisição foi rejeitada pelo servidor"
                    : "O servidor não conseguiu processar a requisição";
            response.setContentType("application/problem+json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter writer = response.getReporter();
            if (writer != null) {
                writer.write(ProblemaHttp.corpo(status, titulo, detalhe, null));
                response.finishResponse();
            }
        } catch (IOException | IllegalStateException e) {
            // Resposta já comprometida ou conexão encerrada: não há como escrever o corpo.
        }
    }
}
