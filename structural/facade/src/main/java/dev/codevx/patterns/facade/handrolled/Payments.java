package dev.codevx.patterns.facade.handrolled;

import java.util.function.Consumer;

/**
 * Takes the money, and knows what it takes: the VIP rule lives here, with the price, so every caller of this part gets
 * it. In the facade, only the callers of the facade would (pitfall 3).
 */
public class Payments {
  private final Consumer<String> log;
  private long taken;
  private int payments;

  public Payments(Consumer<String> log) {
    this.log = log;
  }

  public Payment charge(Cart cart) {
    long amount = cart.vip() ? cart.total() * 90 / 100 : cart.total();
    taken += amount;
    log.accept("card charged " + amount);
    return new Payment("pay-" + ++payments, amount);
  }

  public long taken() {
    return taken;
  }
}
