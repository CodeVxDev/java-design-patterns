package dev.codevx.patterns.facade.spring;


import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * Stands in for the bank: outside the database, so no rollback reaches it. It declines anything over $1,000, and a
 * charge is undone only by asking for a refund.
 */
@Component
public class Payments {
  private final Map<String, Long> taken = new ConcurrentHashMap<>();
  private final AtomicInteger payments = new AtomicInteger();

  public Payment charge(Cart cart) {
    if (cart.total() > 100_000) {
      throw new OrderFailed("card declined");
    }
    Payment payment = new Payment("pay-" + payments.incrementAndGet(), cart.total());
    taken.put(payment.id(), payment.amount());
    return payment;
  }

  public void refund(Payment payment) {
    taken.remove(payment.id());
  }

  /** What the bank holds right now, in cents. */
  public long taken() {
    return taken.values().stream().mapToLong(Long::longValue).sum();
  }
}
