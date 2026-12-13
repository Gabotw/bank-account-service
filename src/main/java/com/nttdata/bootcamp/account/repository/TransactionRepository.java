package com.nttdata.bootcamp.account.repository;

import com.nttdata.bootcamp.account.model.Transaction;
import com.nttdata.bootcamp.account.model.TransactionType;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.time.LocalDateTime;
import java.util.Collection;
import org.springframework.data.repository.reactive.RxJava3CrudRepository;
import org.springframework.stereotype.Repository;

/** Repositorio reactivo (RxJava 3) de movimientos. Sin @Query: solo métodos derivados. */
@Repository
public interface TransactionRepository extends RxJava3CrudRepository<Transaction, String> {

  /** Movimientos de una cuenta, del más reciente al más antiguo. */
  Flowable<Transaction> findByAccountIdOrderByCreatedAtDesc(String accountId);

  /** Cuenta los movimientos de ciertos tipos de una cuenta en un rango de fechas. */
  Single<Long> countByAccountIdAndTypeInAndCreatedAtBetween(
      String accountId, Collection<TransactionType> types, LocalDateTime from, LocalDateTime to);

  /** Movimientos en un rango de fechas (para reportes). */
  Flowable<Transaction> findByCreatedAtBetween(LocalDateTime from, LocalDateTime to);
}
