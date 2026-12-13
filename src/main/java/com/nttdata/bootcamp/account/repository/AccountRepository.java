package com.nttdata.bootcamp.account.repository;

import com.nttdata.bootcamp.account.model.Account;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import org.springframework.data.repository.reactive.RxJava3CrudRepository;
import org.springframework.stereotype.Repository;

/** Repositorio reactivo (RxJava 3) de cuentas. Sin @Query: solo métodos derivados. */
@Repository
public interface AccountRepository extends RxJava3CrudRepository<Account, String> {

  /** Cuentas cuyo dueño es el cliente. */
  Flowable<Account> findByCustomerId(String customerId);

  /** Busca una cuenta por su número. */
  Maybe<Account> findByAccountNumber(String accountNumber);
}
