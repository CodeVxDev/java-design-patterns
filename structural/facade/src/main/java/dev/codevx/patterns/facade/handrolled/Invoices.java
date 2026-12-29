package dev.codevx.patterns.facade.handrolled;

import java.util.function.Consumer;

public class Invoices {
  private final Consumer<String> log;

  public Invoices(Consumer<String> log) {
    this.log = log;
  }

  public void create(Cart cart, Payment pay) {
    log.accept("invoice created for " + pay.amount());
  }
}
