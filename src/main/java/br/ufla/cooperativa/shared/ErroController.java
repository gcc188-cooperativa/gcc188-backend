package br.ufla.cooperativa.shared;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Substitui o {@code BasicErrorController} para que erros encaminhados ao {@code /error} — inclusive os
 * rejeitados pelo firewall de URL do Spring Security, antes do MVC — respondam {@code application/problem+json}
 * (RFC 9457), como o contrato exige.
 */
@RestController
public class ErroController implements ErrorController {

    @RequestMapping("${server.error.path:${error.path:/error}}")
    public ResponseEntity<String> erro(HttpServletRequest req) {
        Object atributo = req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = atributo instanceof Integer codigo ? codigo : 500;
        String titulo = switch (status) {
            case 400 -> "Requisição inválida";
            case 401 -> "Não autenticado";
            case 403 -> "Acesso negado";
            case 404 -> "Não encontrado";
            case 405 -> "Método não permitido";
            case 415 -> "Tipo de conteúdo não suportado";
            default -> "Erro";
        };
        String detalhe = status < 500
                ? "A requisição foi rejeitada pelo servidor"
                : "O servidor não conseguiu processar a requisição";
        Object correlacao = req.getAttribute(CorrelationIdFilter.ATRIBUTO_CORRELACAO);
        if (correlacao != null) MDC.put("correlation_id", correlacao.toString());
        try {
            return ResponseEntity.status(status)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .body(ProblemaHttp.corpo(status, titulo, detalhe, null));
        } finally {
            MDC.remove("correlation_id");
        }
    }
}
