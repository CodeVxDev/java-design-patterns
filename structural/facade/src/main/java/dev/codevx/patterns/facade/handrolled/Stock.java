package dev.codevx.patterns.facade.handrolled;

import java.util.function.Consumer;

/** One part of the shop. It works on its own, and doesn't know there is a facade. */
public class Stock {
  private final Consumer<String> log;
  private int available;

  public Stock(int available, Consumer<String> log) {
    this.available = available;
    this.log = log;
  }

  public void reserve(Cart cart) {
    if (available == 0) {
      throw new OrderFailed("sold out");
    }
    available--;
    log.accept("stock reserved");
  }

  public int available() {
    return available;
  }
}
