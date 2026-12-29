package dev.codevx.patterns.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.codevx.patterns.facade.handrolled.OrderFacade;
import dev.codevx.patterns.facade.spring.Cart;
import dev.codevx.patterns.facade.spring.Courier;
import dev.codevx.patterns.facade.spring.Email;
import dev.codevx.patterns.facade.spring.FacadeApp;
import dev.codevx.patterns.facade.spring.Invoices;
import dev.codevx.patterns.facade.spring.OrderFailed;
import dev.codevx.patterns.facade.spring.OrderService;
import dev.codevx.patterns.facade.spring.Payments;
import dev.codevx.patterns.facade.spring.Stock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/** Numbered as in the README: each pitfall shows the failure first, then the fix. */
@SpringBootTest(classes = FacadeApp.class)
@Import(PitfallsTest.FiveCalls.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Facade pitfalls")
class PitfallsTest {

  private static final Cart TOO_MUCH = new Cart("p-1", "mug", 200_000, "Kochi");
  private static final Cart TOO_FAR = new Cart("p-2", "mug", 4900, "Atlantis");

  @Autowired FiveCalls fiveCalls;
  @Autowired OrderService orders;
  @Autowired Stock stock;
  @Autowired Payments payment;
  @Autowired JdbcTemplate jdbc;
  @Autowired JdbcClient client;

  @BeforeEach
  void fiveMugs() {
    jdbc.update("merge into stock key (item) values ('mug', 5)");
  }

  @Test
  @Order(1)
  @DisplayName("1. Pitfall: a facade isn't a transaction: the card is declined, and the mug stays reserved for nobody")
  void theFirstStepStaysDone() {
    assertThatThrownBy(() -> fiveCalls.placeOrder(TOO_MUCH)).hasMessage("card declined");

    assertThat(stock.available("mug")).isEqualTo(4);
  }

  @Test
  @Order(2)
  @DisplayName("1. Fix: @Transactional on the facade's method, and the declined card gives the mug back")
  void theTransactionTakesItBack() {
    assertThatThrownBy(() -> orders.placeOrder(TOO_MUCH)).hasMessage("card declined");

    assertThat(stock.available("mug")).isEqualTo(5);
  }

  @Test
  @Order(3)
  @DisplayName("2. Pitfall: the transaction can't undo the charge: no courier, no order, and the bank keeps the money")
  void theChargeStays() {
    long before = payment.taken();

    assertThatThrownBy(() -> fiveCalls.placeOrderInATransaction(TOO_FAR)).hasMessage("no courier goes to Atlantis");

    assertThat(stock.available("mug")).isEqualTo(5);
    assertThat(payment.taken()).isEqualTo(before + 4900);
  }

  @Test
  @Order(4)
  @DisplayName("2. Fix: whatever lives outside the database is undone by a call: the facade refunds, then rethrows")
  void theFacadeRefunds() {
    long before = payment.taken();

    assertThatThrownBy(() -> orders.placeOrder(TOO_FAR)).isInstanceOf(OrderFailed.class);

    assertThat(stock.available("mug")).isEqualTo(5);
    assertThat(payment.taken()).isEqualTo(before);
  }

  @Test
  @Order(5)
  @DisplayName("3. Pitfall: a VIP discount in the facade is missed by every caller that goes straight to the payment")
  void aRuleInTheFacade() {
    var bank = new dev.codevx.patterns.facade.before.Payments(line -> {});
    var vip = new dev.codevx.patterns.facade.before.Cart("vip-1", 10_000);

    placeOrderWithARule(bank, vip);
    assertThat(bank.taken()).isEqualTo(9_000);

    bank.charge(vip); // the monthly renewal: no order, only a payment
    assertThat(bank.taken()).isEqualTo(9_000 + 10_000);
  }

  @Test
  @Order(6)
  @DisplayName("3. Fix: the rule lives in the part that charges, so an order and a renewal both pay 90%")
  void theRuleInThePart() {
    var bank = new dev.codevx.patterns.facade.handrolled.Payments(line -> {});
    var facade = new OrderFacade(new dev.codevx.patterns.facade.handrolled.Stock(1, line -> {}), bank,
        new dev.codevx.patterns.facade.handrolled.Courier(line -> {}),
        new dev.codevx.patterns.facade.handrolled.Invoices(line -> {}),
        new dev.codevx.patterns.facade.handrolled.Email(line -> {}));
    var vip = new dev.codevx.patterns.facade.handrolled.Cart("vip-1", 10_000, true);

    facade.placeOrder(vip);
    bank.charge(vip);

    assertThat(bank.taken()).isEqualTo(9_000 + 9_000);
  }

  @Test
  @Order(7)
  @DisplayName("4. Pitfall: queryForObject doesn't return null for a missing row, it throws EmptyResultDataAccessException")
  void noRowThrows() {
    assertThatThrownBy(() -> jdbc.queryForObject(
            "select amount from invoices where cart_id = ?", Long.class, "no-such-cart"))
        .isInstanceOf(EmptyResultDataAccessException.class)
        .hasMessage("Incorrect result size: expected 1, actual 0");
  }

  @Test
  @Order(8)
  @DisplayName("4. Fix: when a row may be missing, ask for an Optional: JdbcClient's query(...).optional()")
  void noRowIsEmpty() {
    assertThat(client.sql("select amount from invoices where cart_id = ?").param("no-such-cart")
        .query(Long.class).optional()).isEmpty();
  }

  /** The video's code G: a business rule in the facade. */
  private static void placeOrderWithARule(
      dev.codevx.patterns.facade.before.Payments bank, dev.codevx.patterns.facade.before.Cart cart) {
    boolean isVip = cart.id().startsWith("vip");
    bank.charge(isVip
        ? new dev.codevx.patterns.facade.before.Cart(cart.id(), cart.total() * 90 / 100)
        : cart);
  }

  /** The video's five lines over the Spring parts, first with nothing around them, then in a transaction only. */
  static class FiveCalls {
    private final Stock stock;
    private final Payments payment;
    private final Courier courier;
    private final Invoices invoices;
    private final Email email;

    FiveCalls(Stock stock, Payments payment, Courier courier, Invoices invoices, Email email) {
      this.stock = stock;
      this.payment = payment;
      this.courier = courier;
      this.invoices = invoices;
      this.email = email;
    }

    public void placeOrder(Cart cart) {
      stock.reserve(cart);
      var pay = payment.charge(cart);
      var ship = courier.book(cart);
      invoices.create(cart, pay);
      email.confirm(cart, ship);
    }

    @Transactional
    public void placeOrderInATransaction(Cart cart) {
      placeOrder(cart);
    }
  }
}
