package dev.codevx.patterns.adapter.spring;

import java.util.Map;
import java.util.TreeSet;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Run: ./mvnw -pl structural/adapter spring-boot:run */
@SpringBootApplication
public class AdapterApp {
  public static void main(String[] args) {
    SpringApplication.run(AdapterApp.class, args);
  }

  @Bean
  ApplicationRunner demo(Checkout checkout, Map<String, Gateway> gateways) {
    return args -> {
      System.out.println("The Gateway beans: " + new TreeSet<>(gateways.keySet()));
      System.out.println("pay with bank: " + checkout.pay("bank", 4900));
      System.out.println("pay with otherBank: " + checkout.pay("otherBank", 4900));
      try {
        checkout.pay("bank", 200_000);
      } catch (PaymentFailed e) {
        System.out.println("pay too much with bank: PaymentFailed, " + e.getMessage());
      }
    };
  }
}
