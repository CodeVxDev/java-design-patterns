package dev.codevx.patterns.adapter.before;

/** The bank's own client. Prints what it was asked to charge, so a wrong unit shows. */
public class SandboxBank implements BankSdk {
  @Override
  public int makePayment(String currency, double amount) {
    if (amount <= 0) {
      return 422;
    }
    System.out.println("  bank: charged $" + amount);
    return 200;
  }
}
