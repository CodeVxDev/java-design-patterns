package dev.codevx.patterns.adapter.handrolled;

/** Knows Gateway and nothing else: no bank, no dollars, no status codes. */
public class Checkout {
  private final Gateway gateway;

  public Checkout(Gateway gateway) {
    this.gateway = gateway;
  }

  public String pay(String orderId, long amt) {
    Receipt receipt = gateway.charge(amt);
    return orderId + " paid, receipt " + receipt.id();
  }
}
