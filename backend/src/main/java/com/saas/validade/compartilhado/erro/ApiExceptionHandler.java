package com.saas.validade.compartilhado.erro;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Respostas de erro no formato RFC 9457 (ProblemDetail). Os demais erros do Spring MVC vêm da classe base.
 * Nenhuma resposta repete o valor enviado (RN32): o handler de validação nunca lê getRejectedValue.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    static final String TITULO_DADOS_INVALIDOS = "Dados inválidos";
    static final String DETALHE_CAMPOS = "Confira os campos indicados.";
    static final String DETALHE_ILEGIVEL = "Não foi possível ler os dados enviados.";
    private static final String MENSAGEM_PADRAO = "Valor inválido";

    /** Uma mensagem por campo: a primeira restrição desta lista; depois, as outras em ordem alfabética do código. */
    private static final List<String> PRIORIDADE = List.of("NotBlank", "NotNull", "Size", "Email");

    private static final Comparator<FieldError> POR_PRIORIDADE = Comparator
            .comparingInt(ApiExceptionHandler::posicaoNaPrioridade)
            .thenComparing(erro -> erro.getCode() == null ? "" : erro.getCode());

    /** 400 de Bean Validation: {@code campos} é um objeto campo -> mensagem, com uma mensagem por campo. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, FieldError> escolhido = new TreeMap<>();
        for (FieldError erro : ex.getBindingResult().getFieldErrors()) {
            escolhido.merge(erro.getField(), erro,
                    (atual, novo) -> POR_PRIORIDADE.compare(novo, atual) < 0 ? novo : atual);
        }
        Map<String, String> campos = new TreeMap<>();
        escolhido.forEach((campo, erro) -> campos.put(campo, mensagem(erro)));

        ProblemDetail corpo = dadosInvalidos(DETALHE_CAMPOS);
        corpo.setProperty("campos", campos);
        return handleExceptionInternal(ex, corpo, headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Corpo vazio ou malformado (RN33): mensagem geral, sem campos e sem detalhes do parser. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(ex, dadosInvalidos(DETALHE_ILEGIVEL), headers, HttpStatus.BAD_REQUEST,
                request);
    }

    @ExceptionHandler(NaoEncontradoException.class)
    ProblemDetail naoEncontrado(NaoEncontradoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    ProblemDetail conflito(ConflitoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    ProblemDetail requisicaoInvalida(RequisicaoInvalidaException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    ProblemDetail credenciaisInvalidas(CredenciaisInvalidasException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(SessaoInvalidaException.class)
    ProblemDetail sessaoInvalida(SessaoInvalidaException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    /** Ex.: dois cadastros simultâneos com o mesmo e-mail passam pela checagem e batem na constraint unique. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integridade(DataIntegrityViolationException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Conflito com dados existentes");
    }

    private static ProblemDetail dadosInvalidos(String detalhe) {
        ProblemDetail corpo = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalhe);
        corpo.setTitle(TITULO_DADOS_INVALIDOS);
        return corpo;
    }

    /** Usa só a mensagem da anotação. Nunca o valor enviado (getRejectedValue), que pode ser a senha. */
    private static String mensagem(FieldError erro) {
        String mensagem = erro.getDefaultMessage();
        return mensagem == null || mensagem.isBlank() ? MENSAGEM_PADRAO : mensagem;
    }

    private static int posicaoNaPrioridade(FieldError erro) {
        int posicao = PRIORIDADE.indexOf(erro.getCode());
        return posicao < 0 ? PRIORIDADE.size() : posicao;
    }
}
