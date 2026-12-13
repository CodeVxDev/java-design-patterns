package dev.codevx.patterns.adapter.spring.otherbank;

import java.util.concurrent.atomic.AtomicInteger;

/** Another bank, another API: cents and a lower-case currency in, an object out. */
public class OtherBankApi {
  public record Payment(String id) {}

  private final AtomicInteger payments = new AtomicInteger();

  public Payment pay(long cents, String currency) {
    return new Payment("other-" + payments.incrementAndGet());
  }
}
