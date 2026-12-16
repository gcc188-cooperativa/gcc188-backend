"""Hooks do Schemathesis no CI do backend.

- Completa o duplo envio de CSRF: a autenticação dinâmica define ACCESS_TOKEN no jar de
  cookies, e este hook garante o cookie XSRF-TOKEN equivalente ao cabeçalho configurado.
- Impede que o fuzzer altere, inative ou redefina a senha do administrador usado para
  autenticar (id 1), o que interromperia o restante da execução. A proteção cobre apenas
  os métodos que mudam estado em /usuarios/{id}.
"""

import schemathesis

CSRF_COOKIE = "XSRF-TOKEN"
CSRF_TOKEN = "schemathesis-csrf-token"
ADMIN_ID = "1"


@schemathesis.hook("map_cookies")
def garantir_cookie_csrf(ctx, cookies):
    atualizados = dict(cookies or {})
    atualizados[CSRF_COOKIE] = CSRF_TOKEN
    return atualizados


@schemathesis.hook("map_headers")
def garantir_cabecalho_csrf(ctx, headers):
    atualizados = dict(headers or {})
    atualizados["X-XSRF-TOKEN"] = CSRF_TOKEN
    return atualizados


@schemathesis.hook("filter_case")
def proteger_administrador(ctx, case):
    metodo = str(case.operation.method).upper()
    if metodo not in {"PUT", "PATCH", "POST"}:
        return True
    if not str(case.operation.path).startswith("/usuarios/"):
        return True
    return str(case.path_parameters.get("id")) != ADMIN_ID
