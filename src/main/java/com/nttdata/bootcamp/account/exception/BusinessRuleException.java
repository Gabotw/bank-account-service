package com.nttdata.bootcamp.account.exception;

/** Se lanza cuando una operación viola una regla de negocio (HTTP 422). */
public class BusinessRuleException extends RuntimeException {

  /** Crea la excepción con un mensaje descriptivo. */
  public BusinessRuleException(String message) {
    super(message);
  }
}
