package dev.codevx.patterns.facade.spring;


/** A part said no. Unchecked, so it rolls the transaction back: a checked exception wouldn't, by default. */
public class OrderFailed extends RuntimeException {
  public OrderFailed(String reason) {
    super(reason);
  }
}
