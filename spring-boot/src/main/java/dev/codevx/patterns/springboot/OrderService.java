package dev.codevx.patterns.springboot;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The controller doesn't get this class but a subclass that Spring generates, OrderService$$SpringCGLIB$$0.
 * That proxy opens the transaction and then calls the real find().
 */
@Service
public class OrderService {
  private final OrderRepository orders;

  public OrderService(OrderRepository orders) {
    this.orders = orders;
  }

  @Transactional(readOnly = true)
  public Order find(long id) {
    return orders.find(id);
  }
}
