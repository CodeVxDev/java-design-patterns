package dev.codevx.patterns.adapter.spring;

import dev.codevx.patterns.adapter.spring.otherbank.OtherBankApi;
import org.springframework.stereotype.Component;

/**
 * The second bank. In the video it replaces the first one; here both stay, so there are two Gateway beans and
 * Checkout picks one by name (pitfall 3).
 */
@Component("otherBank")
public class OtherBankAdapter
    implements Gateway {
  private final OtherBankApi api = new OtherBankApi();

  @Override
  public Receipt charge(long amt) {
    var p = api.pay(amt, "usd");
    return new Receipt(
        p.id(), amt);
  }
}
