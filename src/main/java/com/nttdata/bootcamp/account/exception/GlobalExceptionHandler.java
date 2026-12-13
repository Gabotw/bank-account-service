package com.nttdata.bootcamp.account.exception;

import com.nttdata.bootcamp.account.dto.ErrorResponse;
import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebInputException;

/** Convierte las excepciones en respuestas HTTP homogéneas. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  /** 404: el recurso no existe. */
  @ExceptionHandler(ResourceNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
    log.warn("Recurso no encontrado: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(ErrorResponse.of("NOT_FOUND", ex.getMessage()));
  }

  /** 422: se violó una regla de negocio. */
  @ExceptionHandler(BusinessRuleException.class)
  public ResponseEntity<ErrorResponse> handleBusiness(BusinessRuleException ex) {
    log.warn("Regla de negocio: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
        .body(ErrorResponse.of("BUSINESS_RULE", ex.getMessage()));
  }

  /** 503: un microservicio dependiente no respondió (circuit breaker / timeout). */
  @ExceptionHandler(ServiceUnavailableException.class)
  public ResponseEntity<ErrorResponse> handleUnavailable(ServiceUnavailableException ex) {
    log.error("Servicio no disponible: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(ErrorResponse.of("SERVICE_UNAVAILABLE", ex.getMessage()));
  }

  /** 400: el body no cumple las validaciones. */
  @ExceptionHandler(WebExchangeBindException.class)
  public ResponseEntity<ErrorResponse> handleValidation(WebExchangeBindException ex) {
    List<String> details =
        ex.getFieldErrors().stream()
            .map(f -> f.getField() + ": " + f.getDefaultMessage())
            .toList();
    return ResponseEntity.badRequest()
        .body(new ErrorResponse("VALIDATION_ERROR", "Datos inválidos", details,
            LocalDateTime.now()));
  }

  /** 400: parámetros de la petición inválidos (fechas, tipos). */
  @ExceptionHandler(ServerWebInputException.class)
  public ResponseEntity<ErrorResponse> handleInput(ServerWebInputException ex) {
    return ResponseEntity.badRequest()
        .body(ErrorResponse.of("BAD_REQUEST", String.valueOf(ex.getReason())));
  }

  /** 500: error no controlado. */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
    log.error("Error no controlado", ex);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(ErrorResponse.of("INTERNAL_ERROR", "Error interno del servidor"));
  }
}
