package dev.codevx.patterns.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.codevx.patterns.facade.before.MobileApi;
import dev.codevx.patterns.facade.handrolled.Cart;
import dev.codevx.patterns.facade.handrolled.Courier;
import dev.codevx.patterns.facade.handrolled.Email;
import dev.codevx.patterns.facade.handrolled.Invoices;
import dev.codevx.patterns.facade.handrolled.OrderFacade;
import dev.codevx.patterns.facade.handrolled.OrderFailed;
import dev.codevx.patterns.facade.handrolled.Payment;
import dev.codevx.patterns.facade.handrolled.Payments;
import dev.codevx.patterns.facade.handrolled.Stock;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Facade, by hand")
class HandRolledTest {

  private final List<String> log = new ArrayList<>();
  private final Stock stock = new Stock(1, log::add);
  private final Payments payment = new Payments(log::add);
  private final Invoices invoices = new Invoices(log::add);
  private final OrderFacade orders =
      new OrderFacade(stock, payment, new Courier(log::add), invoices, new Email(log::add));

  @Test
  @DisplayName("One call runs all five steps, always in the same order")
  void fiveStepsInOrder() {
    orders.placeOrder(new Cart("cart-1", 4900, false));

    assertThat(log).containsExactly(
        "stock reserved", "card charged 4900", "courier booked", "invoice created for 4900", "email sent with ship-1");
  }

  @Test
  @DisplayName("Sold out: a caller with its own five calls charged the card first; through the facade nobody can")
  void theOrderIsInOnePlace() {
    List<String> copy = new ArrayList<>();
    var soldOut = new dev.codevx.patterns.facade.before.Stock(0, copy::add);
    var bank = new dev.codevx.patterns.facade.before.Payments(copy::add);
    MobileApi mobile = new MobileApi(soldOut, bank, new dev.codevx.patterns.facade.before.Courier(copy::add),
        new dev.codevx.patterns.facade.before.Email(copy::add));

    assertThatThrownBy(() -> mobile.checkout(new dev.codevx.patterns.facade.before.Cart("cart-1", 4900)))
        .hasMessage("sold out");
    assertThat(bank.taken()).isEqualTo(4900);

    orders.placeOrder(new Cart("cart-2", 4900, false));
    assertThatThrownBy(() -> orders.placeOrder(new Cart("cart-3", 4900, false)))
        .isInstanceOf(OrderFailed.class).hasMessage("sold out");
    assertThat(payment.taken()).isEqualTo(4900); // cart-2's, nothing for cart-3
  }

  @Test
  @DisplayName("The parts don't know the facade exists: none of them has it as a field, a parameter or a result")
  void thePartsDontKnow() {
    for (Class<?> part : List.of(Stock.class, Payments.class, Courier.class, Invoices.class, Email.class)) {
      Stream<Class<?>> fields = Stream.of(part.getDeclaredFields()).map(Field::getType);
      Stream<Class<?>> parameters = Stream.<Executable>concat(
              Stream.of(part.getDeclaredMethods()), Stream.of(part.getDeclaredConstructors()))
          .flatMap(e -> Stream.of(e.getParameterTypes()));
      Stream<Class<?>> results = Stream.of(part.getDeclaredMethods()).map(m -> m.getReturnType());

      assertThat(Stream.of(fields, parameters, results).flatMap(s -> s)).doesNotContain(OrderFacade.class);
    }
  }

  @Test
  @DisplayName("The parts stay open: a caller that needs one of them uses it directly, without placing an order")
  void aPartOnItsOwn() {
    invoices.create(new Cart("cart-1", 4900, false), new Payment("pay-1", 4900));

    assertThat(log).containsExactly("invoice created for 4900");
  }
}
