package dev.codevx.patterns.facade.before;


import java.util.function.Consumer;

// Run without a build: java src/main/java/dev/codevx/patterns/facade/before/Demo.java
public class Demo {
  public static void main(String[] args) {
    Consumer<String> log = line -> System.out.println("  " + line);
    Stock stock = new Stock(2, log);
    Payments payment = new Payments(log);
    Courier courier = new Courier(log);
    Email email = new Email(log);
    WebController web = new WebController(stock, payment, courier, new Invoices(log), email);
    MobileApi mobile = new MobileApi(stock, payment, courier, email);

    System.out.println("The web controller makes the five calls itself:");
    web.checkout(new Cart("cart-1", 4900));
    System.out.println("The mobile API's copy has no invoice:");
    mobile.checkout(new Cart("cart-2", 4900));

    System.out.println("Now both items are sold. The web controller asks the stock first:");
    try {
      web.checkout(new Cart("cart-3", 4900));
    } catch (OrderFailed e) {
      System.out.println("  " + e.getMessage() + ", and nobody was charged");
    }
    System.out.println("The mobile API's copy asks too late:");
    try {
      mobile.checkout(new Cart("cart-4", 4900));
    } catch (OrderFailed e) {
      System.out.println("  " + e.getMessage() + ", after the card was charged");
    }
  }
}
