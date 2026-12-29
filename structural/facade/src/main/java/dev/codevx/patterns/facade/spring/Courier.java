package dev.codevx.patterns.facade.spring;


import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/** Stands in for the courier's API. It delivers almost everywhere. */
@Component
public class Courier {
  private final AtomicInteger shipments = new AtomicInteger();

  public Shipment book(Cart cart) {
    if (cart.city().equals("Atlantis")) {
      throw new OrderFailed("no courier goes to Atlantis");
    }
    return new Shipment("ship-" + shipments.incrementAndGet());
  }
}
