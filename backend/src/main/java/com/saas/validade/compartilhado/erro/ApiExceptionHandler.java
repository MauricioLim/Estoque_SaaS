package com.saas.validade.compartilhado.erro;

import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Respostas de erro no formato RFC 9457 (ProblemDetail). Os demais erros do Spring MVC vêm da classe base,
 * com o detail trocado por um texto genérico em português (handleExceptionInternal).
 * Nenhuma resposta repete o valor enviado (RN32): o handler de validação nunca lê getRejectedValue.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    static final String TITULO_DADOS_INVALIDOS = "Dados inválidos";
    static final String DETALHE_CAMPOS = "Confira os campos indicados.";
    static final String DETALHE_ILEGIVEL = "Não foi possível ler os dados enviados.";
    private static final String MENSAGEM_PADRAO = "Valor inválido";

    static final String DETALHE_PARAMETRO = "Parâmetro inválido.";
    static final String DETALHE_PARAMETRO_AUSENTE = "Parâmetro obrigatório ausente.";
    static final String DETALHE_FORMATO = "Formato de dados não suportado. Envie JSON.";
    static final String DETALHE_METODO = "Método não permitido para este endereço.";
    static final String DETALHE_NAO_ENCONTRADO = "Recurso não encontrado.";
    static final String DETALHE_NAO_ACEITAVEL = "Formato de resposta não suportado.";
    static final String DETALHE_GRANDE_DEMAIS = "Os dados enviados são grandes demais.";
    static final String DETALHE_REQUISICAO = "Requisição inválida.";
    static final String DETALHE_INTERNO = "Erro interno. Tente novamente mais tarde.";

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
        // super: o corpo já é nosso e não passa pela troca genérica de handleExceptionInternal.
        return super.handleExceptionInternal(ex, corpo, headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Corpo vazio ou malformado (RN33): mensagem geral, sem campos e sem detalhes do parser. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return super.handleExceptionInternal(ex, dadosInvalidos(DETALHE_ILEGIVEL), headers, HttpStatus.BAD_REQUEST,
                request);
    }

    /**
     * Demais erros tratados pela classe base (id não numérico, Content-Type errado, método errado, rota
     * inexistente etc.): o detail padrão do Spring vem em inglês e repete o valor enviado (RN30, RN32).
     * Troca o corpo por um detail genérico em português. Status e cabeçalhos (Allow, Accept) ficam iguais.
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ProblemDetail generico = ProblemDetail.forStatusAndDetail(statusCode, detalheGenerico(ex, statusCode));
        return super.handleExceptionInternal(ex, generico, headers, statusCode, request);
    }

    static String detalheGenerico(Exception ex, HttpStatusCode status) {
        // 5xx primeiro: ConversionNotSupportedException (500) também é um TypeMismatchException.
        if (status.is5xxServerError()) {
            return DETALHE_INTERNO;
        }
        if (ex instanceof MissingServletRequestParameterException) {
            return DETALHE_PARAMETRO_AUSENTE;
        }
        if (ex instanceof TypeMismatchException || ex instanceof ServletRequestBindingException
                || ex instanceof HandlerMethodValidationException) {
            return DETALHE_PARAMETRO;
        }
        return switch (status.value()) {
            case 404 -> DETALHE_NAO_ENCONTRADO;
            case 405 -> DETALHE_METODO;
            case 406 -> DETALHE_NAO_ACEITAVEL;
            case 413 -> DETALHE_GRANDE_DEMAIS;
            case 415 -> DETALHE_FORMATO;
            default -> DETALHE_REQUISICAO;
        };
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
