package dev.codevx.patterns.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.codevx.patterns.adapter.handrolled.SandboxBank;
import dev.codevx.patterns.adapter.spring.BankAdapter;
import dev.codevx.patterns.adapter.spring.Checkout;
import dev.codevx.patterns.adapter.spring.Gateway;
import dev.codevx.patterns.adapter.spring.OtherBankAdapter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/** Numbered as in the README: each pitfall shows the failure first, then the fix. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Adapter pitfalls")
class PitfallsTest {

  @Test
  @Order(1)
  @DisplayName("1. Pitfall: Arrays.asList is a view of the array: set changes the array, and add and remove throw")
  void asListIsAView() {
    String[] array = {"a", "b"};
    List<String> list = Arrays.asList(array);

    list.set(0, "x");

    assertThat(array).containsExactly("x", "b");
    assertThatThrownBy(() -> list.add("y")).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> list.remove("b")).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @Order(2)
  @DisplayName("1. Fix: copy it, new ArrayList<>(Arrays.asList(array)), and the list grows on its own")
  void copyTheView() {
    String[] array = {"a", "b"};
    List<String> list = new ArrayList<>(Arrays.asList(array));

    list.add("y");
    list.set(0, "x");

    assertThat(list).containsExactly("x", "b", "y");
    assertThat(array).containsExactly("a", "b");
  }

  @Test
  @Order(3)
  @DisplayName("2. Pitfall: casting the bank's dollars back to cents loses one: (long) (0.29 * 100) is 28")
  void aCastLosesACent() {
    SandboxBank bank = new SandboxBank();
    new dev.codevx.patterns.adapter.handrolled.BankAdapter(bank).charge(29);

    long cast = (long) (bank.settledTotal() * 100);

    assertThat(cast).isEqualTo(28);
  }

  @Test
  @Order(4)
  @DisplayName("2. Fix: the adapter rounds, Math.round(dollars * 100), and every amount up to $1,000 survives")
  void roundingKeepsEveryCent() {
    for (long amt = 1; amt <= 100_000; amt++) {
      var adapter = new dev.codevx.patterns.adapter.handrolled.BankAdapter(new SandboxBank());
      adapter.charge(amt);
      assertThat(adapter.settled()).isEqualTo(amt);
    }
  }

  @Test
  @Order(5)
  @DisplayName("3. Pitfall: with a second adapter, a plain 'Gateway gateway' parameter fails at startup: two beans match")
  void twoAdaptersBreakASingleInjection() {
    try (var context = new AnnotationConfigApplicationContext(BankAdapter.class, OneGateway.class)) {
      assertThat(context.getBean(OneGateway.class).gateway).isInstanceOf(BankAdapter.class);
    }
    assertThatThrownBy(() -> new AnnotationConfigApplicationContext(
            BankAdapter.class, OtherBankAdapter.class, OneGateway.class))
        .isInstanceOf(UnsatisfiedDependencyException.class)
        .hasRootCauseInstanceOf(NoUniqueBeanDefinitionException.class);
  }

  @Test
  @Order(6)
  @DisplayName("3. Fix: inject Map<String, Gateway> and pick the bank by its bean name")
  void theMapTakesBoth() {
    try (var context = new AnnotationConfigApplicationContext(
        BankAdapter.class, OtherBankAdapter.class, Checkout.class)) {
      Checkout checkout = context.getBean(Checkout.class);
      assertThat(checkout.pay("bank", 4900).id()).isEqualTo("bank-1");
      assertThat(checkout.pay("otherBank", 4900).id()).isEqualTo("other-1");
    }
  }

  /** A caller written when there was only one bank. */
  static class OneGateway {
    final Gateway gateway;

    OneGateway(Gateway gateway) {
      this.gateway = gateway;
    }
  }
}
