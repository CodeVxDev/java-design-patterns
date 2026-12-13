package dev.codevx.patterns.adapter.before;

public class Receipts {
  void save(String orderId, long amt) {
    System.out.println("  receipt saved: " + orderId + ", " + amt + " cents");
  }
}
