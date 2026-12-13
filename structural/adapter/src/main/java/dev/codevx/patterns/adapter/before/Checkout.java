package dev.codevx.patterns.adapter.before;

/** Converts cents to dollars and reads the status code itself. So does every other caller of the SDK. */
public class Checkout {
  private final BankSdk sdk;
  private final Receipts receipts;

  public Checkout(BankSdk sdk, Receipts receipts) {
    this.sdk = sdk;
    this.receipts = receipts;
  }

  public void pay(String orderId, long amt) {
    int code = sdk.makePayment(
        "USD", amt / 100.0);
    if (code != 200) {
      throw new PaymentFailed(code);
    }
    receipts.save(orderId, amt);
  }
}
