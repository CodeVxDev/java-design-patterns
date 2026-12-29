package dev.codevx.patterns.facade.handrolled;


/**
 * The facade: one simple method in front of the five parts, and the one place that knows the steps and their order. It
 * converts nothing (that would be an Adapter), and it has no business rules of its own: only the order of the calls.
 *
 * <p>It isn't a transaction either. If a step fails, the ones before it stay done; the Spring version deals with that
 * (pitfalls 1 and 2).
 */
public class OrderFacade {
  private final Stock stock;
  private final Payments payment;
  private final Courier courier;
  private final Invoices invoices;
  private final Email email;

  public OrderFacade(Stock stock, Payments payment, Courier courier, Invoices invoices, Email email) {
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
}
