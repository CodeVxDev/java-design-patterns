package dev.codevx.patterns.facade.before;


/**
 * The same five calls, written again, and this copy drifted: it charges the card before it checks the stock, and it
 * never creates the invoice. Nothing stops it from compiling.
 */
public class MobileApi {
  private final Stock stock;
  private final Payments payment;
  private final Courier courier;
  private final Email email;

  public MobileApi(Stock stock, Payments payment, Courier courier, Email email) {
    this.stock = stock;
    this.payment = payment;
    this.courier = courier;
    this.email = email;
  }

  public void checkout(Cart cart) {
    // in the mobile API
    var pay = payment.charge(cart);
    stock.reserve(cart);
    var ship = courier.book(cart);
    email.confirm(cart, ship);
  }
}
