package br.edu.ifrn.chamados.exception;

import br.edu.ifrn.chamados.dto.ErroResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Objects;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(AuthenticationException.class)
        public ResponseEntity<ErroResponse> tratarAutenticacaoInvalida(
                        AuthenticationException exception,
                        HttpServletRequest request
        ) {
                return criarResposta(HttpStatus.UNAUTHORIZED, "Credenciais inválidas", request);
        }

        @ExceptionHandler(AcessoNegadoException.class)
        public ResponseEntity<ErroResponse> tratarAcessoNegado(
                        AcessoNegadoException exception,
                        HttpServletRequest request
        ) {
                return criarResposta(HttpStatus.FORBIDDEN, exception.getMessage(), request);
        }

        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<ErroResponse> tratarPermissaoNegada(
                        AccessDeniedException exception,
                        HttpServletRequest request
        ) {
                return criarResposta(HttpStatus.FORBIDDEN, "Acesso negado para este perfil", request);
        }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> tratarRecursoNaoEncontrado(
            RecursoNaoEncontradoException exception,
            HttpServletRequest request
    ) {
        return criarResposta(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponse> tratarRegraNegocio(
            RegraNegocioException exception,
            HttpServletRequest request
    ) {
        return criarResposta(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

        @ExceptionHandler(FiltroInvalidoException.class)
        public ResponseEntity<ErroResponse> tratarFiltroInvalido(
                        FiltroInvalidoException exception,
                        HttpServletRequest request
        ) {
                return criarResposta(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
        }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> tratarArgumentoNaoValidado(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        String mensagem = exception.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining("; "));

        if (mensagem.isBlank()) {
            mensagem = "Dados inválidos";
        }

        return criarResposta(HttpStatus.BAD_REQUEST, mensagem, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> tratarMensagemNaoLegivel(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {
        return criarResposta(
                HttpStatus.BAD_REQUEST,
                "Corpo da requisição inválido ou incompatível com o formato esperado",
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> tratarTipoDeArgumentoInvalido(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request
    ) {
        String parametro = Objects.toString(exception.getName(), "parâmetro");
        return criarResposta(
                HttpStatus.BAD_REQUEST,
                "Parâmetro inválido: " + parametro,
                request
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> tratarViolacaoDeIntegridade(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        return criarResposta(
                HttpStatus.CONFLICT,
                "Violação de integridade dos dados",
                request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> tratarErroInterno(
            Exception exception,
            HttpServletRequest request
    ) {
        return criarResposta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno do servidor",
                request
        );
    }

    private ResponseEntity<ErroResponse> criarResposta(
            HttpStatus status,
            String mensagem,
            HttpServletRequest request
    ) {
        ErroResponse corpo = new ErroResponse(
                Instant.now(),
                status.value(),
                mensagem,
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(corpo);
    }
}
