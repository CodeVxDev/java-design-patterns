package dev.codevx.patterns.facade.spring;


import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Run: ./mvnw -pl structural/facade spring-boot:run */
@SpringBootApplication
public class FacadeApp {
  public static void main(String[] args) {
    SpringApplication.run(FacadeApp.class, args);
  }

  @Bean
  ApplicationRunner demo(OrderService orders, Stock stock, Payments payment, InvoiceCount invoices) {
    return args -> {
      System.out.println("at the start: " + state(stock, payment, invoices));
      orders.placeOrder(new Cart("cart-1", "book", 4900, "Kochi"));
      System.out.println("placed: " + state(stock, payment, invoices));
      for (Cart cart : new Cart[] {
          new Cart("cart-2", "book", 200_000, "Kochi"), new Cart("cart-3", "book", 4900, "Atlantis")}) {
        try {
          orders.placeOrder(cart);
        } catch (OrderFailed e) {
          System.out.println(e.getMessage() + ": " + state(stock, payment, invoices));
        }
      }
      System.out.println("invoices counted by hand: " + invoices.byHand());
      System.out.println("and through JdbcTemplate: " + invoices.throughTheTemplate());
    };
  }

  private static String state(Stock stock, Payments payment, InvoiceCount invoices) {
    return "stock " + stock.available("book") + ", taken " + payment.taken()
        + ", invoices " + invoices.throughTheTemplate();
  }
}
