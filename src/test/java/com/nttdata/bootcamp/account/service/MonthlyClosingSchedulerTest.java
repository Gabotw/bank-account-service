package com.nttdata.bootcamp.account.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.reactivex.rxjava3.core.Flowable;
import org.junit.jupiter.api.Test;

class MonthlyClosingSchedulerTest {

  @Test
  void closesPreviousMonth() {
    MonthlyClosingService service = mock(MonthlyClosingService.class);
    when(service.close(null)).thenReturn(Flowable.empty());

    new MonthlyClosingScheduler(service).closePreviousMonth();

    verify(service).close(null);
  }
}
