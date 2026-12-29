package dev.codevx.patterns.facade.before;

import java.util.function.Consumer;

public class Email {
  private final Consumer<String> log;

  public Email(Consumer<String> log) {
    this.log = log;
  }

  public void confirm(Cart cart, Shipment ship) {
    log.accept("email sent with " + ship.id());
  }
}
