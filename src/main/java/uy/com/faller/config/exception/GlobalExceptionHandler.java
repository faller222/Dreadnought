package uy.com.faller.config.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.List;

/**
 * Manejador global de excepciones de la capa web.
 * Centraliza el manejo de errores transformando cualquier excepción en un {@link ErrorResponse}
 * uniforme, aislando los detalles internos de implementación.
 *
 * <p>Hereda de {@link ResponseEntityExceptionHandler} para cubrir también los errores que resuelve
 * el propio framework (JSON malformado, ruta inexistente, método no permitido, media type no
 * soportado). Sin esa cobertura, la excepción escapa al despacho interno hacia {@code /error} y el
 * cliente recibe una respuesta sin cuerpo.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Intercepta errores de validación causados por campos inválidos en los DTOs de entrada.
     * Retorna una respuesta JSON detallada con los campos específicos que fallaron y el motivo.
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        List<ErrorResponse.FieldErrorDetail> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fieldError -> new ErrorResponse.FieldErrorDetail(
                        fieldError.getField(),
                        fieldError.getDefaultMessage()
                ))
                .toList();

        return ResponseEntity
                .badRequest()
                .body(errorResponse(HttpStatus.BAD_REQUEST, "La validación del payload ha fallado", errors));
    }

    /**
     * Parámetro de ruta o de query con un tipo incompatible, por ejemplo un id que no es un UUID.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = "El parámetro '" + ex.getName() + "' tiene un formato inválido";
        log.warn("Solicitud rechazada por tipo de parámetro inválido: {}", message);
        return ResponseEntity.badRequest().body(errorResponse(HttpStatus.BAD_REQUEST, message, List.of()));
    }

    /**
     * Invariante de dominio violada que no llegó a ser capturada por la validación de entrada.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("Solicitud rechazada por invariante de dominio: {}", ex.getMessage());
        return ResponseEntity.badRequest()
                .body(errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of()));
    }

    /**
     * Red de contención: ningún error abandona el servicio sin cuerpo ni sin quedar registrado.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Error no controlado procesando la solicitud", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servicio", List.of()));
    }

    /**
     * Unifica el cuerpo de todas las excepciones que resuelve la clase padre para que el contrato
     * de error sea uno solo en toda la API.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request
    ) {
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        log.warn("Solicitud rechazada con estado {}: {}", status.value(), ex.getMessage());
        return new ResponseEntity<>(
                errorResponse(status, status.getReasonPhrase(), List.of()),
                headers,
                status
        );
    }

    private static ErrorResponse errorResponse(
            HttpStatus status,
            String message,
            List<ErrorResponse.FieldErrorDetail> errors
    ) {
        return new ErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message, errors);
    }
}
