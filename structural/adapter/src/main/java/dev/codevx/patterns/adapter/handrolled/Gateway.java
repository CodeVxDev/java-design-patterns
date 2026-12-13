package dev.codevx.patterns.adapter.handrolled;

/** The interface your code is written against: cents in, a receipt out, and PaymentFailed when the bank says no. */
public interface Gateway {
  Receipt charge(long amt);
}
