package dev.codevx.patterns.facade.spring;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The facade under the name most Spring code gives it. The five calls are the video's; around them is what a facade in
 * production also decides: what happens to the steps already done when a later one fails.
 *
 * <p>The transaction takes the rows back (stock, invoice). It can't take the money back, because the bank isn't in the
 * database, so the facade asks for a refund itself. That is still only the order of the calls, not a business rule.
 *
 * <p>The constructor is the one Lombok's {@code @RequiredArgsConstructor} would generate, written out.
 */
@Service
public class OrderService {
  private final Stock stock;
  private final Payments payment;
  private final Courier courier;
  private final Invoices invoices;
  private final Email email;

  public OrderService(Stock stock, Payments payment, Courier courier, Invoices invoices, Email email) {
    this.stock = stock;
    this.payment = payment;
    this.courier = courier;
    this.invoices = invoices;
    this.email = email;
  }

  @Transactional
  public void placeOrder(Cart cart) {
    stock.reserve(cart);
    var pay = payment.charge(cart);
    try {
      var ship = courier.book(cart);
      invoices.create(cart, pay);
      email.confirm(cart, ship);
    } catch (RuntimeException e) {
      payment.refund(pay);
      throw e;
    }
  }
}
