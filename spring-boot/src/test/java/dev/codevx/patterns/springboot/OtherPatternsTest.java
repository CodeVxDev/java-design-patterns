package dev.codevx.patterns.springboot;

import static org.assertj.core.api.Assertions.assertThat;

import com.zaxxer.hikari.HikariDataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinitionVisitor;
import org.springframework.beans.factory.support.GenericBeanDefinition;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.health.contributor.CompositeHealthContributor;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthContributor;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.jdbc.DatabaseDriver;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.ast.MethodReference;
import org.springframework.expression.spel.ast.StringLiteral;
import org.springframework.expression.spel.standard.SpelExpression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.client.RestClient;

/** The patterns that come up less often. Some are looser: the idea, without the exact classes from the book. */
@SpringBootTest(classes = ShopApp.class)
@Import({OtherPatternsTest.Cleanup.class, OtherPatternsTest.Sale.class, OtherPatternsTest.Coupons.class,
    OtherPatternsTest.Checks.class})
@DisplayName("The other patterns, in a Spring Boot app")
class OtherPatternsTest {

  @Test
  @DisplayName("Abstract Factory: the profile picks the whole set, so a real database never gets a fake gateway")
  void aProfilePicksTheSet() {
    assertThat(setFor("prod")).containsExactly("postgres", "bank");
    assertThat(setFor("local")).containsExactly("in-memory", "fake");
  }

  private static List<String> setFor(String profile) {
    try (var spring = new AnnotationConfigApplicationContext()) {
      spring.getEnvironment().setActiveProfiles(profile);
      spring.register(Prod.class, Local.class);
      spring.refresh();
      return List.of(spring.getBean("database", String.class), spring.getBean("gateway", String.class));
    }
  }

  @Configuration
  @Profile("prod")
  static class Prod {
    @Bean
    String database() {
      return "postgres";
    }

    @Bean
    String gateway() {
      return "bank";
    }
  }

  @Configuration
  @Profile("local")
  static class Local {
    @Bean
    String database() {
      return "in-memory";
    }

    @Bean
    String gateway() {
      return "fake";
    }
  }

  @Test
  @DisplayName("Prototype: restClient.mutate() starts from a copy, and the first client keeps its own settings")
  void mutateCopies() {
    RestClient shop = RestClient.builder().defaultHeader("X-App", "shop").build();

    assertThat(headersOf(shop.mutate().defaultHeader("X-Region", "eu"))).containsExactly("X-App", "X-Region");
    assertThat(headersOf(shop.mutate())).containsExactly("X-App");
  }

  private static Set<String> headersOf(RestClient.Builder builder) {
    Set<String> names = new TreeSet<>();
    builder.defaultHeaders(headers -> names.addAll(headers.headerNames()));
    return names;
  }

  @Test
  @DisplayName("Composite: a group of health checks answers like a single one, and one DOWN makes it DOWN")
  void aGroupAnswersLikeOne(@Autowired HealthEndpoint health) {
    assertThat(health.healthForPath("payments", "bank").getStatus()).isEqualTo(Status.UP);
    assertThat(health.healthForPath("payments", "fraud").getStatus()).isEqualTo(Status.DOWN);
    assertThat(health.healthForPath("payments").getStatus()).isEqualTo(Status.DOWN); // the group
    assertThat(health.health().getStatus()).isEqualTo(Status.DOWN); // and the group it is in
  }

  static class Checks {
    @Bean
    HealthContributor payments() {
      HealthIndicator bank = () -> Health.up().build();
      HealthIndicator fraud = () -> Health.down().build();
      return CompositeHealthContributor.fromMap(Map.of("bank", bank, "fraud", fraud));
    }
  }

  @Test
  @DisplayName("Command: Spring turns a @Scheduled method into an object, which can be kept and run later")
  void aScheduledMethodIsAnObject(@Autowired ScheduledTaskHolder scheduler, @Autowired Cleanup cleanup) {
    ScheduledTask task = scheduler.getScheduledTasks().iterator().next();
    assertThat(cleanup.runs).isZero();

    task.getTask().getRunnable().run();

    assertThat(cleanup.runs).isEqualTo(1);
  }

  @EnableScheduling
  static class Cleanup {
    int runs;

    @Scheduled(initialDelay = 3_600_000, fixedDelay = 3_600_000) // not before this test is over
    public void removeOldCarts() {
      runs++;
    }
  }

  @Test
  @DisplayName("Interpreter: SpEL parses hasRole('ADMIN') into a tree, and evaluates it for each caller")
  void anExpressionIsATree() {
    Expression rule = new SpelExpressionParser().parseExpression("hasRole('ADMIN')");

    var root = ((SpelExpression) rule).getAST();
    assertThat(root).isInstanceOf(MethodReference.class);
    assertThat(root.getChild(0)).isInstanceOf(StringLiteral.class);
    assertThat(rule.getValue(new Caller("ADMIN"), Boolean.class)).isTrue();
    assertThat(rule.getValue(new Caller("USER"), Boolean.class)).isFalse();
  }

  public record Caller(String role) {
    public boolean hasRole(String wanted) {
      return role.equals(wanted);
    }
  }

  @Test
  @DisplayName("Iterator: a Page from Spring Data goes straight into a for-each loop")
  void aPageCanBeLooped() {
    Page<String> page = new PageImpl<>(List.of("lamp", "mug"));

    List<String> seen = new ArrayList<>();
    for (String item : page) {
      seen.add(item);
    }

    assertThat(seen).containsExactly("lamp", "mug");
  }

  @Test
  @DisplayName("Visitor: BeanDefinitionVisitor walks through a bean's definition and fills in each ${...}")
  void placeholdersAreFilledIn() {
    var definition = new GenericBeanDefinition();
    definition.getPropertyValues().add("url", "${db.url}");

    new BeanDefinitionVisitor(text -> text.replace("${db.url}", "jdbc:h2:mem")).visitBeanDefinition(definition);

    assertThat(definition.getPropertyValues().get("url")).isEqualTo("jdbc:h2:mem");
  }

  @Test
  @DisplayName("Memento: NESTED goes back to a savepoint: the coupon is undone, the rest of the order stays")
  void nestedGoesBack(@Autowired Sale sale, @Autowired Coupons coupons, @Autowired JdbcTemplate jdbc) {
    sale.place();

    assertThat(coupons.hadSavepoint()).isTrue();
    assertThat(jdbc.queryForList("select id from orders where id > 100 order by id", Long.class))
        .containsExactly(101L, 103L); // 102 was the coupon
  }

  static class Sale {
    private final JdbcTemplate jdbc;
    private final Coupons coupons;

    Sale(JdbcTemplate jdbc, Coupons coupons) {
      this.jdbc = jdbc;
      this.coupons = coupons;
    }

    @Transactional
    public void place() {
      jdbc.update("insert into orders (id, status) values (101, 'NEW')");
      try {
        coupons.use();
      } catch (IllegalStateException expired) {
        // the order goes on without the coupon
      }
      jdbc.update("insert into orders (id, status) values (103, 'NEW')");
    }
  }

  static class Coupons {
    private final JdbcTemplate jdbc;
    private boolean hadSavepoint;

    Coupons(JdbcTemplate jdbc) {
      this.jdbc = jdbc;
    }

    /** A method and not the field: the test holds a proxy of this class, and a proxy's own fields are empty. */
    public boolean hadSavepoint() {
      return hadSavepoint;
    }

    @Transactional(propagation = Propagation.NESTED)
    public void use() {
      hadSavepoint = TransactionAspectSupport.currentTransactionStatus().hasSavepoint();
      jdbc.update("insert into orders (id, status) values (102, 'NEW')");
      throw new IllegalStateException("the coupon has expired");
    }
  }

  @Test
  @DisplayName("Bridge: your code uses the JDBC API, and Spring Boot picks the driver behind it from the URL")
  void theUrlPicksTheDriver(@Autowired DataSource db) {
    assertThat(((HikariDataSource) db).getDriverClassName()).isEqualTo("org.h2.Driver"); // this app never names it
    assertThat(DatabaseDriver.fromJdbcUrl("jdbc:postgresql://db/shop")).isEqualTo(DatabaseDriver.POSTGRESQL);
    assertThat(DatabaseDriver.fromJdbcUrl("jdbc:mysql://db/shop")).isEqualTo(DatabaseDriver.MYSQL);
  }

  @Test
  @DisplayName("Flyweight, in the JDK, not in Spring: Integer.valueOf(127) always returns the same object")
  void smallIntegersAreShared() {
    assertThat(Integer.valueOf(127)).isSameAs(Integer.valueOf(127));
  }
}
