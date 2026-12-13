package dev.codevx.patterns.adapter.spring.banksdk;

/** The bank's own client. Declines anything over $1,000 with its own status code, 402. */
public class SandboxBank implements BankSdk {
  @Override
  public int makePayment(String currency, double amount) {
    return amount > 1000 ? 402 : 200;
  }
}
