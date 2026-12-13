package dev.codevx.patterns.adapter.handrolled;

/**
 * The adapter: implements your interface, holds the SDK inside, and translates both ways. It is the only class that
 * knows the bank counts in dollars and answers with a status code.
 *
 * <p>Only translation belongs here. "No charges over $500" is a business rule, so it stays with your code.
 */
public class BankAdapter
    implements Gateway, Settlements {
  final BankSdk sdk;
  private int payments;

  public BankAdapter(BankSdk sdk) {
    this.sdk = sdk;
  }

  @Override
  public Receipt charge(long amt) {
    int code = sdk.makePayment(
        "USD", amt / 100.0);
    return toReceipt(code, amt);
  }

  /** Dollars back to cents: round, never cast (pitfall 2). */
  @Override
  public long settled() {
    return Math.round(sdk.settledTotal() * 100);
  }

  private Receipt toReceipt(int code, long amt) {
    if (code != 200) {
      throw new PaymentFailed(code);
    }
    return new Receipt("bank-" + ++payments, amt);
  }
}
