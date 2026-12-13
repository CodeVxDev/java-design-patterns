package dev.codevx.patterns.adapter.handrolled;

/** The bank's own client. Declines anything over $1,000 with its own status code, 402. */
public class SandboxBank implements BankSdk {
  private double total;

  @Override
  public int makePayment(String currency, double amount) {
    if (amount > 1000) {
      return 402;
    }
    total += amount;
    return 200;
  }

  @Override
  public double settledTotal() {
    return total;
  }
}
