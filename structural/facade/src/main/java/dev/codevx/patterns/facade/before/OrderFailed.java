package dev.codevx.patterns.facade.before;

/** A part said no: sold out, or the card was declined. */
public class OrderFailed extends RuntimeException {
  public OrderFailed(String reason) {
    super(reason);
  }
}
