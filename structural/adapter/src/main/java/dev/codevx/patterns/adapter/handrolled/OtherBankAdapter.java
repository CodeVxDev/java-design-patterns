package dev.codevx.patterns.adapter.handrolled;

/** A new bank is one new adapter. No caller changes. */
public class OtherBankAdapter
    implements Gateway {
  private final OtherBankApi api;

  public OtherBankAdapter(OtherBankApi api) {
    this.api = api;
  }

  @Override
  public Receipt charge(long amt) {
    var p = api.pay(amt, "usd");
    return new Receipt(
        p.id(), amt);
  }
}
