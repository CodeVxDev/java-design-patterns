package dev.codevx.patterns.adapter.handrolled;

/** Another bank, another API: cents and a lower-case currency in, an object out. */
public class OtherBankApi {
  public record Payment(String id) {}

  private int payments;

  public Payment pay(long cents, String currency) {
    return new Payment("other-" + ++payments);
  }
}
