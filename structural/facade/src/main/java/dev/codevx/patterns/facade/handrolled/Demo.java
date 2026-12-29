package dev.codevx.patterns.facade.handrolled;


import java.util.function.Consumer;

// Run without a build: java src/main/java/dev/codevx/patterns/facade/handrolled/Demo.java
public class Demo {
  public static void main(String[] args) {
    Consumer<String> log = line -> System.out.println("  " + line);
    Stock stock = new Stock(2, log);
    Payments payment = new Payments(log);
    Invoices invoices = new Invoices(log);
    OrderFacade orders = new OrderFacade(stock, payment, new Courier(log), invoices, new Email(log));

    System.out.println("The web controller makes one call, orders.placeOrder(cart):");
    orders.placeOrder(new Cart("cart-1", 4900, false));
    System.out.println("The mobile API makes the same one, and can't forget a step:");
    orders.placeOrder(new Cart("cart-2", 4900, true));

    System.out.println("Now both items are sold, and nobody is charged, whoever calls:");
    try {
      orders.placeOrder(new Cart("cart-3", 4900, false));
    } catch (OrderFailed e) {
      System.out.println("  " + e.getMessage() + ", taken so far: " + payment.taken());
    }

    System.out.println("The parts still work on their own: the admin tool sends one invoice again:");
    invoices.create(new Cart("cart-1", 4900, false), new Payment("pay-1", 4900));
  }
}
