package dev.codevx.patterns.facade.before;

import java.util.function.Consumer;

public class Payments {
  private final Consumer<String> log;
  private long taken;
  private int payments;

  public Payments(Consumer<String> log) {
    this.log = log;
  }

  public Payment charge(Cart cart) {
    taken += cart.total();
    log.accept("card charged " + cart.total());
    return new Payment("pay-" + ++payments, cart.total());
  }

  public long taken() {
    return taken;
  }
}
