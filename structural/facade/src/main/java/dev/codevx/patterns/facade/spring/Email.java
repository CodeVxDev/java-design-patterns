package dev.codevx.patterns.facade.spring;


import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

/** Stands in for the mail server. */
@Component
public class Email {
  private final List<String> sent = new CopyOnWriteArrayList<>();

  public void confirm(Cart cart, Shipment ship) {
    sent.add(cart.id() + " ships as " + ship.id());
  }

  public List<String> sent() {
    return List.copyOf(sent);
  }
}
