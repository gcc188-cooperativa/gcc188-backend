package br.ufla.cooperativa.shared;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Rejeita parâmetro de consulta tipado presente e vazio (ex.: {@code status=}). O Spring converte string
 * vazia em {@code null} para enums, números, booleanos e datas, aceitando a requisição como se o filtro não
 * tivesse sido informado; o contrato OpenAPI não permite string vazia nesses parâmetros.
 */
@Component
public class ParametrosConsultaInterceptor implements HandlerInterceptor, WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (handler instanceof HandlerMethod hm) {
            for (MethodParameter p : hm.getMethodParameters()) {
                RequestParam rp = p.getParameterAnnotation(RequestParam.class);
                if (rp == null || p.getParameterType() == String.class) continue;
                String nome = StringUtils.hasText(rp.name()) ? rp.name() : rp.value();
                String[] valores = request.getParameterValues(nome);
                if (valores == null) continue;
                for (String v : valores) {
                    if (v.isEmpty()) {
                        throw new RequisicaoInvalidaException("Parâmetro de consulta sem valor: " + nome);
                    }
                }
            }
        }
        return true;
    }
}
