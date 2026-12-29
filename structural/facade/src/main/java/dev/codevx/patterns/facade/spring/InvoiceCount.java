package dev.codevx.patterns.facade.spring;


import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** The same query twice: by hand, then through JdbcTemplate, a facade you already use. */
@Component
public class InvoiceCount {
  private final DataSource ds;
  private final JdbcTemplate jdbc;

  public InvoiceCount(DataSource ds, JdbcTemplate jdbc) {
    this.ds = ds;
    this.jdbc = jdbc;
  }

  /** Three resources to open and close, a cursor to move, and a checked exception for the caller. */
  public long byHand() throws SQLException {
    String sql = "select count(*) from invoices";
    try (var con = ds.getConnection();
         var ps = con.prepareStatement(
             sql);
         var rs = ps.executeQuery()) {
      rs.next();
      return rs.getLong(1);
    }
  }

  /** The template opens and closes all three, and turns an SQLException into an unchecked DataAccessException. */
  public long throughTheTemplate() {
    String sql = "select count(*) from invoices";
    return jdbc.queryForObject(
        sql, Long.class);
  }
}
