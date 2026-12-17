package com.saas.validade.compartilhado.erro;

/** Token válido, mas o usuário não existe mais na empresa do token ou está inativo (ADR 0004). */
public class SessaoInvalidaException extends RuntimeException {

    public SessaoInvalidaException() {
        super("Sessão inválida. Faça login novamente.");
    }
}
