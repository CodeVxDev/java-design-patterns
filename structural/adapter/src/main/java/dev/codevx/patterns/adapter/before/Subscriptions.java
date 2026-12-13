package dev.codevx.patterns.adapter.before;

/**
 * A second caller, which forgot the conversion. It compiles, because Java widens a long to a double, and the bank
 * charges a hundred times too much.
 */
public class Subscriptions {
  private final BankSdk sdk;
  private final Receipts receipts;

  public Subscriptions(BankSdk sdk, Receipts receipts) {
    this.sdk = sdk;
    this.receipts = receipts;
  }

  public void renew(String subscriptionId, long amt) {
    int code = sdk.makePayment("USD", amt);
    if (code != 200) {
      throw new PaymentFailed(code);
    }
    receipts.save(subscriptionId, amt);
  }
}
