package dev.codevx.patterns.adapter.handrolled;

/** The bank's interface, as its SDK ships it: dollars as a double in, a status code out. You can't change it. */
public interface BankSdk {
  int makePayment(String currency,
                  double amount);

  /** The total collected so far, in dollars. */
  double settledTotal();
}
