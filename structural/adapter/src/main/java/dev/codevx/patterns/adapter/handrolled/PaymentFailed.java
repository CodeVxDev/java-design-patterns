package dev.codevx.patterns.adapter.handrolled;

/** The payment didn't go through. Our own exception, so callers never see a bank's status code. */
public class PaymentFailed extends RuntimeException {
  public PaymentFailed(int code) {
    super("bank answered " + code);
  }
}
