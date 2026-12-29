package dev.codevx.patterns.facade.spring;


import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Keeps the stock in the database. The rule "never below zero" is its own, not the facade's. */
@Component
public class Stock {
  private final JdbcTemplate jdbc;

  public Stock(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void reserve(Cart cart) {
    int rows = jdbc.update(
        "update stock set available = available - 1 where item = ? and available > 0", cart.item());
    if (rows == 0) {
      throw new OrderFailed("sold out");
    }
  }

  public int available(String item) {
    return jdbc.queryForObject("select available from stock where item = ?", Integer.class, item);
  }
}
