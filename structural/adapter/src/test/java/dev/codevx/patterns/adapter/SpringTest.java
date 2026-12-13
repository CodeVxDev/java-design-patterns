package dev.codevx.patterns.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.codevx.patterns.adapter.spring.AdapterApp;
import dev.codevx.patterns.adapter.spring.Checkout;
import dev.codevx.patterns.adapter.spring.Gateway;
import dev.codevx.patterns.adapter.spring.PaymentFailed;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = AdapterApp.class)
@DisplayName("Adapter, in Spring")
class SpringTest {

  @Autowired Checkout checkout;
  @Autowired Map<String, Gateway> gateways;

  @Test
  @DisplayName("Each adapter is a bean, and Map<String, Gateway> holds them all by name")
  void everyAdapterIsInTheMap() {
    assertThat(gateways).containsOnlyKeys("bank", "otherBank");
  }

  @Test
  @DisplayName("Checkout pays through either bank, and gets the same kind of Receipt")
  void paysThroughEitherBank() {
    assertThat(checkout.pay("bank", 4900).id()).startsWith("bank-");
    assertThat(checkout.pay("otherBank", 4900).id()).startsWith("other-");
  }

  @Test
  @DisplayName("A declined payment and an unknown bank both reach the caller as your own exceptions")
  void failsInYourTerms() {
    assertThatThrownBy(() -> checkout.pay("bank", 200_000)).isInstanceOf(PaymentFailed.class);
    assertThatThrownBy(() -> checkout.pay("thirdBank", 4900)).hasMessage("no gateway named thirdBank");
  }
}
