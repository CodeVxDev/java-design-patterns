package dev.codevx.patterns.adapter.spring;

import dev.codevx.patterns.adapter.spring.banksdk.BankSdk;
import dev.codevx.patterns.adapter.spring.banksdk.SandboxBank;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * A bean, and the only class that imports this bank's code. Named "bank", the key Checkout finds it under.
 *
 * <p>It makes its own client so that stays true. A real client needs an API key: take it as a constructor
 * parameter ({@code @Value}) and build the client here.
 */
@Component("bank")
public class BankAdapter
    implements Gateway {
  final BankSdk sdk = new SandboxBank();
  private final AtomicInteger payments = new AtomicInteger();

  @Override
  public Receipt charge(long amt) {
    int code = sdk.makePayment(
        "USD", amt / 100.0);
    return toReceipt(code, amt);
  }

  private Receipt toReceipt(int code, long amt) {
    if (code != 200) {
      throw new PaymentFailed(code);
    }
    return new Receipt("bank-" + payments.incrementAndGet(), amt);
  }
}
