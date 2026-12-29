package dev.codevx.patterns.facade.spring;


import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class Invoices {
  private final JdbcTemplate jdbc;

  public Invoices(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void create(Cart cart, Payment pay) {
    jdbc.update("insert into invoices (cart_id, amount) values (?, ?)", cart.id(), pay.amount());
  }
}
