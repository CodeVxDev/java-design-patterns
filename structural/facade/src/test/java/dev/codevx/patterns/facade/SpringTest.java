package dev.codevx.patterns.facade;

import static org.assertj.core.api.Assertions.assertThat;

import com.zaxxer.hikari.HikariDataSource;
import dev.codevx.patterns.facade.spring.Cart;
import dev.codevx.patterns.facade.spring.Email;
import dev.codevx.patterns.facade.spring.FacadeApp;
import dev.codevx.patterns.facade.spring.InvoiceCount;
import dev.codevx.patterns.facade.spring.OrderService;
import dev.codevx.patterns.facade.spring.Stock;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(classes = FacadeApp.class)
@DisplayName("Facade, in Spring")
class SpringTest {

  @Autowired OrderService orders;
  @Autowired Stock stock;
  @Autowired Email email;
  @Autowired InvoiceCount invoices;
  @Autowired JdbcTemplate jdbc;
  @Autowired DataSource ds;

  @Test
  @DisplayName("The controller calls placeOrder once: a row leaves the stock, an invoice is saved, an email goes out")
  void placesAnOrder() throws SQLException {
    jdbc.update("insert into stock (item, available) values ('lamp', 5)");
    long before = invoices.byHand();

    orders.placeOrder(new Cart("s-1", "lamp", 4900, "Kochi"));

    assertThat(stock.available("lamp")).isEqualTo(4);
    assertThat(invoices.byHand()).isEqualTo(before + 1);
    assertThat(email.sent()).anyMatch(line -> line.startsWith("s-1 ships as"));
  }

  @Test
  @DisplayName("JdbcTemplate is a facade over JDBC: one call gives the count the three resources gave")
  void theTemplateHidesJdbc() throws SQLException {
    assertThat(invoices.throughTheTemplate()).isEqualTo(invoices.byHand());
  }

  @Test
  @DisplayName("The template closes what it opens: a hundred counts through a pool of ten leave no connection in use")
  void theTemplateCloses() {
    HikariDataSource pool = (HikariDataSource) ds;

    for (int i = 0; i < 100; i++) {
      invoices.throughTheTemplate();
    }

    assertThat(pool.getMaximumPoolSize()).isEqualTo(10);
    assertThat(pool.getHikariPoolMXBean().getActiveConnections()).isZero();
  }
}
