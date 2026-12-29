package dev.codevx.patterns.facade.before;


/** Knows all five parts, and the order they go in. So does every other caller. */
public class WebController {
  private final Stock stock;
  private final Payments payment;
  private final Courier courier;
  private final Invoices invoices;
  private final Email email;

  public WebController(Stock stock, Payments payment, Courier courier, Invoices invoices, Email email) {
    this.stock = stock;
    this.payment = payment;
    this.courier = courier;
    this.invoices = invoices;
    this.email = email;
  }

  public void checkout(Cart cart) {
    // in the web controller
    stock.reserve(cart);
    var pay = payment.charge(cart);
    var ship = courier.book(cart);
    invoices.create(cart, pay);
    email.confirm(cart, ship);
  }
}
