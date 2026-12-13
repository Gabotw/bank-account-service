package com.nttdata.bootcamp.account.service;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/** Genera números de cuenta de 14 dígitos con prefijo del banco. */
@Component
public class AccountNumberGenerator {

  private static final String BANK_PREFIX = "191";
  private static final int RANDOM_DIGITS = 11;
  private final SecureRandom random = new SecureRandom();

  /** Genera un número de cuenta nuevo. */
  public String next() {
    StringBuilder number = new StringBuilder(BANK_PREFIX);
    random.ints(RANDOM_DIGITS, 0, 10).forEach(number::append);
    return number.toString();
  }
}
