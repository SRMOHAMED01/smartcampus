package ma.ensa.smartcampus.exception;

import lombok.extern.slf4j.Slf4j;
import ma.ensa.smartcampus.dto.ApiError;
import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.context.request.WebRequest;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        String message = switch (status.value()) {
            case 404 -> "Route inconnue.";
            case 405 -> "Méthode refusée.";
            case 415 -> "Contenu JSON attendu.";
            default -> "Données invalides.";
        };
        return new ResponseEntity<>(new ApiError(status.value(), message), headers, status);
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> business(ApiException ex) {
        return ResponseEntity.status(ex.getStatus()).body(new ApiError(ex.getStatus().value(), ex.getMessage()));
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ResponseEntity<ApiError> unavailable(Exception ex) {
        log.error("Persistence failure: {}", ex.getClass().getSimpleName());
        return ResponseEntity.status(503).body(new ApiError(503, "Service indisponible. Réessayez dans un instant."));
    }
}
