package dev.codevx.patterns.springboot;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The patterns to name first in an interview, each where Spring Boot uses it. The ones missing here (a Map of
 * strategies, events, JdbcTemplate) are tested in their pattern's own module: the README says where.
 */
@SpringBootTest(classes = ShopApp.class)
@Import({SpringTest.Orders.class, SpringTest.Mailer.class, SpringTest.Prices.class, SpringTest.Admin.class,
    SpringTest.Plain.class, SpringTest.Annotations.class})
@DisplayName("The patterns inside Spring Boot")
class SpringTest {

  @Autowired ApplicationContext app;

  @AfterEach
  void clearTheTraceId() {
    MDC.clear();
  }

  @Test
  @DisplayName("Singleton: Spring keeps one object per bean, so two beans of one class are two objects")
  void oneObjectPerBean() {
    try (var spring = new AnnotationConfigApplicationContext(Counters.class)) {
      assertThat(spring.getBean("web")).isSameAs(spring.getBean("web"));
      assertThat(spring.getBean("web")).isNotSameAs(spring.getBean("batch"));
    }
  }

  @Configuration
  static class Counters {
    @Bean
    Counter web() {
      return new Counter();
    }

    @Bean
    Counter batch() {
      return new Counter();
    }
  }

  static class Counter {}

  @Test
  @DisplayName("Factory Method: the @Bean method picks the class, and the app only asks for a Gateway")
  void theBeanMethodPicksTheClass() {
    assertThat(gatewayFor(new Props(true))).isInstanceOf(FakeGateway.class);
    assertThat(gatewayFor(new Props(false))).isInstanceOf(BankGateway.class);
  }

  private static Gateway gatewayFor(Props props) {
    try (var spring = new AnnotationConfigApplicationContext()) {
      spring.registerBean(Props.class, () -> props);
      spring.register(Payments.class);
      spring.refresh();
      return spring.getBean(Gateway.class);
    }
  }

  @Configuration
  static class Payments {
    @Bean
    Gateway gateway(Props props) {
      return props.sandbox() ? new FakeGateway() : new BankGateway();
    }
  }

  record Props(boolean sandbox) {}

  interface Gateway {}

  static class FakeGateway implements Gateway {}

  static class BankGateway implements Gateway {}

  @Test
  @DisplayName("BeanFactory is the container; a FactoryBean makes one bean, and & asks for the factory itself")
  void beanFactoryOrFactoryBean() {
    try (var spring = new AnnotationConfigApplicationContext()) {
      spring.registerBean("clock", ClockFactory.class);
      spring.refresh();

      assertThat(spring).isInstanceOf(BeanFactory.class);
      assertThat(spring.getBean("clock")).isInstanceOf(Clock.class);
      assertThat(spring.getBean("&clock")).isInstanceOf(ClockFactory.class);
    }
  }

  static class ClockFactory implements FactoryBean<Clock> {
    @Override
    public Clock getObject() {
      return Clock.systemUTC();
    }

    @Override
    public Class<?> getObjectType() {
      return Clock.class;
    }
  }

  @Test
  @DisplayName("Builder: RestClient.Builder isn't a singleton, so every class that asks for one gets its own")
  void everyClassGetsItsOwnBuilder(@Autowired RestClient.Builder one, @Autowired RestClient.Builder two) {
    assertThat(one).isNotSameAs(two);
  }

  @Test
  @DisplayName("Proxy: @Transactional, @Async, @Cacheable and @PreAuthorize each get you a generated subclass")
  void fourAnnotationsMakeAProxy() {
    for (Class<?> type : List.of(Orders.class, Mailer.class, Prices.class, Admin.class)) {
      assertThat(AopUtils.isCglibProxy(app.getBean(type))).as(type.getSimpleName()).isTrue();
    }
    assertThat(app.getBean(Plain.class).getClass()).isEqualTo(Plain.class);
  }

  static class Orders {
    @Transactional
    public void save() {}
  }

  static class Mailer {
    @Async
    public CompletableFuture<String> traceId() {
      return CompletableFuture.completedFuture(MDC.get("trace"));
    }
  }

  static class Prices {
    @Cacheable("prices")
    public long of(String item) {
      return 4900;
    }
  }

  static class Admin {
    @PreAuthorize("hasRole('ADMIN')")
    public void refund() {}
  }

  static class Plain {}

  @EnableCaching
  @EnableMethodSecurity
  static class Annotations {}

  @Test
  @DisplayName("Decorator: the TaskDecorator bean takes the trace id along to the thread of an @Async task")
  void theTraceIdGoesAlong(@Autowired Mailer mailer) {
    MDC.put("trace", "t-42");

    assertThat(mailer.traceId().join()).isEqualTo("t-42");
    assertThat(CompletableFuture.supplyAsync(() -> MDC.get("trace")).join()).isNull(); // without the decorator
  }

  @Test
  @DisplayName("Template Method: doFilter runs your step once per request, even if the filter comes up twice")
  void oncePerRequest() throws Exception {
    AtomicInteger runs = new AtomicInteger();
    OncePerRequestFilter filter = new OncePerRequestFilter() {
      @Override
      protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain next)
          throws ServletException, IOException {
        runs.incrementAndGet();
        next.doFilter(req, res);
      }
    };

    new MockFilterChain(new HttpServlet() {}, filter, filter)
        .doFilter(new MockHttpServletRequest(), new MockHttpServletResponse());

    assertThat(runs).hasValue(1);
  }

  @Test
  @DisplayName("Strategy: PasswordEncoder picks the algorithm from the hash's prefix, so old passwords still work")
  void theHashNamesItsAlgorithm() {
    PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    assertThat(encoder.encode("lamp")).startsWith("{bcrypt}");
    assertThat(encoder.matches("lamp", "{noop}lamp")).isTrue(); // stored by an app that didn't hash yet
  }
}
