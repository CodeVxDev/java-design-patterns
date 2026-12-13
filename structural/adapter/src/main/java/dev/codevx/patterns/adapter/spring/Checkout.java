package dev.codevx.patterns.adapter.spring;

import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Spring fills the map with every Gateway bean, keyed by bean name: an adapter per bank, and a Strategy to pick
 * one. A third bank is a new adapter class, and this one doesn't change.
 *
 * <p>The constructor is the one Lombok's {@code @RequiredArgsConstructor} would generate, written out.
 */
@Service
public class Checkout {
  private final Map<String, Gateway> gateways;

  public Checkout(Map<String, Gateway> gateways) {
    this.gateways = gateways;
  }

  public Receipt pay(String bank, long amt) {
    Gateway gateway = gateways.get(bank);
    if (gateway == null) {
      throw new IllegalArgumentException("no gateway named " + bank);
    }
    return gateway.charge(amt);
  }
}
