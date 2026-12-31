package dev.codevx.patterns.springboot;

import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** JdbcTemplate is a facade: one call opens, runs and closes everything in JDBC. You only bring toOrder(). */
@Repository
public class OrderRepository {
  private final JdbcTemplate jdbc;

  public OrderRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public Order find(long id) {
    return jdbc.queryForObject("select id, status from orders where id = ?", (rs, i) -> toOrder(rs), id);
  }

  /** Order 7 fails here: its row says LOST (see schema.sql), and the enum has no such value. */
  private Order toOrder(ResultSet rs) throws SQLException {
    return new Order(rs.getLong("id"), Status.valueOf(rs.getString("status")));
  }
}
