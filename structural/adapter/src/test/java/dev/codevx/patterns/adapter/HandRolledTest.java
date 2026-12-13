package dev.codevx.patterns.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.codevx.patterns.adapter.handrolled.BankAdapter;
import dev.codevx.patterns.adapter.handrolled.BankSdk;
import dev.codevx.patterns.adapter.handrolled.Checkout;
import dev.codevx.patterns.adapter.handrolled.Gateway;
import dev.codevx.patterns.adapter.handrolled.OtherBankAdapter;
import dev.codevx.patterns.adapter.handrolled.OtherBankApi;
import dev.codevx.patterns.adapter.handrolled.PaymentFailed;
import dev.codevx.patterns.adapter.handrolled.Receipt;
import dev.codevx.patterns.adapter.handrolled.SandboxBank;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Adapter, by hand")
class HandRolledTest {

  @Test
  @DisplayName("On the way in, the adapter turns charge(4900) into makePayment(USD, 49.0)")
  void translatesTheCall() {
    List<String> calls = new ArrayList<>();

    new BankAdapter(new RecordingBank(calls)).charge(4900);

    assertThat(calls).containsExactly("makePayment(USD, 49.0)");
  }

  @Test
  @DisplayName("On the way out, 200 becomes a Receipt and any other code becomes PaymentFailed")
  void translatesTheAnswer() {
    Gateway gateway = new BankAdapter(new SandboxBank());

    assertThat(gateway.charge(4900)).isEqualTo(new Receipt("bank-1", 4900));
    assertThatThrownBy(() -> gateway.charge(200_000)).isInstanceOf(PaymentFailed.class).hasMessageContaining("402");
  }

  @Test
  @DisplayName("A new bank is one new adapter: the same Checkout works with both")
  void newBankNewAdapter() {
    assertThat(new Checkout(new BankAdapter(new SandboxBank())).pay("order-1", 4900))
        .isEqualTo("order-1 paid, receipt bank-1");
    assertThat(new Checkout(new OtherBankAdapter(new OtherBankApi())).pay("order-1", 4900))
        .isEqualTo("order-1 paid, receipt other-1");
  }

  @Test
  @DisplayName("In tests a one-line fake takes the bank's place, with no SDK and no mocking library")
  void aFakeIsOneLine() {
    Gateway fake =
        amt -> new Receipt("t-1", amt);

    assertThat(new Checkout(fake).pay("order-1", 4900)).isEqualTo("order-1 paid, receipt t-1");
  }

  /** The bank's SDK, writing down each call it gets. */
  record RecordingBank(List<String> calls) implements BankSdk {
    @Override
    public int makePayment(String currency, double amount) {
      calls.add("makePayment(" + currency + ", " + amount + ")");
      return 200;
    }

    @Override
    public double settledTotal() {
      return 0;
    }
  }
}
