package com.nttdata.bootcamp.account.exception;

/** Se lanza cuando un microservicio dependiente no responde a tiempo (HTTP 503). */
public class ServiceUnavailableException extends RuntimeException {

  /** Crea la excepción con un mensaje descriptivo. */
  public ServiceUnavailableException(String message) {
    super(message);
  }
}
