package dev.codevx.patterns.adapter.before;

/** The payment didn't go through. */
public class PaymentFailed extends RuntimeException {
  public PaymentFailed(int code) {
    super("bank answered " + code);
  }
}
