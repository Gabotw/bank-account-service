package com.nttdata.bootcamp.account.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Respuesta de error homogénea para toda la API.
 *
 * @param code código del error
 * @param message descripción legible
 * @param details detalle de validaciones (puede estar vacío)
 * @param timestamp momento del error
 */
public record ErrorResponse(
    String code, String message, List<String> details, LocalDateTime timestamp) {

  /** Crea un error sin detalles. */
  public static ErrorResponse of(String code, String message) {
    return new ErrorResponse(code, message, List.of(), LocalDateTime.now());
  }
}
