package dev.codevx.patterns.springboot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Scope;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;

/** Numbered as in the README: each pitfall shows the failure first, then the fix. */
@SpringBootTest(classes = ShopApp.class)
@Import({PitfallsTest.Greeter.class, PitfallsTest.Cart.class, PitfallsTest.Checkout.class, PitfallsTest.Cashier.class,
    PitfallsTest.Email.class})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Spring Boot pitfalls: the question that comes after the pattern")
class PitfallsTest {

  // 1. Singleton

  @Test
  @org.junit.jupiter.api.Order(1)
  @DisplayName("1. Pitfall: a field in a singleton is shared by all requests, so Asha is greeted as Ravi")
  void aFieldIsShared(@Autowired Greeter greeter) {
    String asha = greeter.greet("Asha", () -> greeter.greet("Ravi", () -> {}));

    assertThat(asha).isEqualTo("Hello Ravi");
  }

  @Test
  @org.junit.jupiter.api.Order(2)
  @DisplayName("1. Fix: a parameter or a local variable belongs to one request, and Asha is greeted as Asha")
  void aParameterIsNot(@Autowired Greeter greeter) {
    String asha = greeter.greetFixed("Asha", () -> greeter.greetFixed("Ravi", () -> {}));

    assertThat(asha).isEqualTo("Hello Asha");
  }

  /** The two lines of greet(), with room for another request to come in between them. */
  static class Greeter {
    private String user; // shared!

    String greet(String name, Runnable otherRequest) {
      user = name;
      CompletableFuture.runAsync(otherRequest).join(); // on another thread, as in a web server
      return "Hello " + user;
    }

    String greetFixed(String name, Runnable otherRequest) {
      String user = name;
      CompletableFuture.runAsync(otherRequest).join();
      return "Hello " + user;
    }
  }

  // 2. Builder

  /** Answers each request with the address it went to, so these tests need no server. */
  private static final ClientHttpRequestFactory ECHO = (uri, method) -> {
    var request = new MockClientHttpRequest(method, uri);
    request.setResponse(new MockClientHttpResponse(uri.toString().getBytes(), HttpStatus.OK));
    return request;
  };

  @Test
  @org.junit.jupiter.api.Order(3)
  @DisplayName("2. Pitfall: two services share a RestClient.Builder, and the second calls the server of the first")
  void aSharedBuilderRemembers() {
    RestClient.Builder shared = RestClient.builder().requestFactory(ECHO);
    shared.baseUrl("http://rates").build();
    RestClient stock = shared.build(); // never asked for a base URL

    assertThat(stock.get().uri("/lamp").retrieve().body(String.class)).isEqualTo("http://rates/lamp");
  }

  @Test
  @org.junit.jupiter.api.Order(4)
  @DisplayName("2. Fix: inject it: Spring Boot's builder has prototype scope, so each service gets a new one")
  void eachServiceGetsItsOwn(@Autowired RestClient.Builder rates, @Autowired RestClient.Builder stock) {
    rates.baseUrl("http://rates").build();

    RestClient client = stock.requestFactory(ECHO).build();
    assertThat(client.get().uri("/lamp").retrieve().body(String.class)).isEqualTo("/lamp");
  }

  // 3. Prototype scope

  @Test
  @org.junit.jupiter.api.Order(5)
  @DisplayName("3. Pitfall: a singleton gets its prototype bean once, so the next customer finds a lamp in the cart")
  void injectedOnce(@Autowired Checkout checkout) {
    checkout.cart.items.add("lamp"); // the first customer

    assertThat(checkout.cart.items).containsExactly("lamp"); // the next one
  }

  @Test
  @org.junit.jupiter.api.Order(6)
  @DisplayName("3. Fix: ask an ObjectProvider each time: a new cart, and an empty one, since the scope never copies")
  void askedForEachTime(@Autowired Checkout checkout) {
    checkout.carts.getObject().items.add("lamp");

    assertThat(checkout.carts.getObject().items).isEmpty();
  }

  @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
  static class Cart {
    final List<String> items = new ArrayList<>();
  }

  static class Checkout {
    final Cart cart;
    final ObjectProvider<Cart> carts;

    Checkout(Cart cart, ObjectProvider<Cart> carts) {
      this.cart = cart;
      this.carts = carts;
    }
  }

  // 4. Observer

  @Test
  @org.junit.jupiter.api.Order(7)
  @DisplayName("4. Pitfall: an @EventListener runs inside the payment, so a failed email rolls the payment back")
  void theListenerFailsThePayment(@Autowired Cashier cashier) {
    assertThatThrownBy(() -> cashier.pay(41, new OrderPaid(41))).hasMessage("email is down");

    assertThat(cashier.isSaved(41)).isFalse();
  }

  @Test
  @org.junit.jupiter.api.Order(8)
  @DisplayName("4. Fix: a @TransactionalEventListener runs after the commit, so a failed email can't undo it")
  void afterTheCommitItCannot(@Autowired Cashier cashier, @Autowired Email email) {
    cashier.pay(42, new OrderPaidForGood(42));

    assertThat(email.tried).contains(42L); // it ran, and failed
    assertThat(cashier.isSaved(42)).isTrue();
  }

  /** The same news twice, so that each listener below hears only its own. */
  record OrderPaid(long id) {}

  record OrderPaidForGood(long id) {}

  static class Cashier {
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    Cashier(JdbcTemplate jdbc, ApplicationEventPublisher events) {
      this.jdbc = jdbc;
      this.events = events;
    }

    @Transactional
    public void pay(long id, Object event) {
      jdbc.update("insert into orders (id, status) values (?, 'PAID')", id);
      events.publishEvent(event);
    }

    public boolean isSaved(long id) {
      return jdbc.queryForObject("select count(*) from orders where id = ?", Integer.class, id) == 1;
    }
  }

  static class Email {
    final List<Long> tried = new ArrayList<>();

    @EventListener
    void on(OrderPaid event) {
      throw new IllegalStateException("email is down");
    }

    @TransactionalEventListener
    void on(OrderPaidForGood event) {
      tried.add(event.id());
      throw new IllegalStateException("email is down");
    }
  }
}
