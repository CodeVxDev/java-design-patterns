package dev.codevx.patterns.springboot;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.web.client.RestClient;

/**
 * A small shop with Spring Security and Actuator. The demo sends it one GET /orders/7, which fails at the last
 * step, and reads the patterns off the stack trace.
 *
 * <p>Run: ./mvnw -pl spring-boot spring-boot:run
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class) // nobody logs in here
public class ShopApp {
  private static final Map<String, String> PATTERNS = Map.of(
      "ApplicationFilterChain.doFilter", "Chain of Responsibility",
      "OncePerRequestFilter.doFilter", "Template Method",
      "RequestMappingHandlerAdapter.handleInternal", "Adapter",
      "OrderService$$SpringCGLIB$$0.find", "Proxy",
      "JdbcTemplate.queryForObject", "Facade");

  public static void main(String[] args) {
    try (var app = SpringApplication.run(ShopApp.class, args)) {
      String port = app.getEnvironment().getProperty("local.server.port");
      String answer = RestClient.create("http://localhost:" + port)
          .get().uri("/orders/7").header("X-Key", "demo")
          .exchange((req, res) -> res.getStatusCode().value() + " " + new String(res.getBody().readAllBytes()));
      var calls = app.getBean(LastFailure.class).calls();

      System.out.println("GET /orders/7 answered " + answer);
      System.out.println("Its stack trace has " + calls.size() + " calls. The patterns among them, in order:");
      Set<String> shown = new HashSet<>();
      for (String call : calls) {
        if (PATTERNS.containsKey(call) && shown.add(call)) {
          System.out.printf("  %-45s %s%n", call, PATTERNS.get(call));
        }
      }
    }
  }
}
