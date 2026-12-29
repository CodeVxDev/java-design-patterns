package dev.codevx.patterns.facade.handrolled;

import java.util.function.Consumer;

public class Courier {
  private final Consumer<String> log;
  private int shipments;

  public Courier(Consumer<String> log) {
    this.log = log;
  }

  public Shipment book(Cart cart) {
    log.accept("courier booked");
    return new Shipment("ship-" + ++shipments);
  }
}
