package com.saas.validade.compartilhado.erro;

import org.junit.jupiter.api.Test;
import org.springframework.beans.ConversionNotSupportedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.context.request.ServletWebRequest;

import static org.assertj.core.api.Assertions.assertThat;

/** B2: erros da classe base do Spring saem com detail genérico em português, sem o valor enviado. */
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();
    private final ServletWebRequest request =
            new ServletWebRequest(new MockHttpServletRequest(), new MockHttpServletResponse());

    @Test
    void parametroObrigatorioAusenteNaoRepeteONomeEmIngles() throws Exception {
        ResponseEntity<Object> resposta = handler.handleException(
                new MissingServletRequestParameterException("parametroEnviadoQa", "String"), request);

        ProblemDetail corpo = (ProblemDetail) resposta.getBody();
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(corpo.getDetail()).isEqualTo("Parâmetro obrigatório ausente.");
    }

    @Test
    void erroInternoDaClasseBaseNaoRepeteOValor() throws Exception {
        ResponseEntity<Object> resposta = handler.handleException(
                new ConversionNotSupportedException("valor-enviado-qa", Long.class, null), request);

        ProblemDetail corpo = (ProblemDetail) resposta.getBody();
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(corpo.getDetail()).isEqualTo("Erro interno. Tente novamente mais tarde.");
        assertThat(corpo.toString()).doesNotContain("valor-enviado-qa");
    }

    @Test
    void respostasPropriasNaoPassamPelaTrocaGenerica() {
        assertThat(handler.naoEncontrado(new NaoEncontradoException("Usuário não encontrado")).getDetail())
                .isEqualTo("Usuário não encontrado");
        assertThat(handler.conflito(new ConflitoException("E-mail já cadastrado")).getDetail())
                .isEqualTo("E-mail já cadastrado");
    }
}
