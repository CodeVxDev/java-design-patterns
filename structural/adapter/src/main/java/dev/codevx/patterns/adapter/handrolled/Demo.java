package dev.codevx.patterns.adapter.handrolled;

// Run without a build: java src/main/java/dev/codevx/patterns/adapter/handrolled/Demo.java
public class Demo {
  public static void main(String[] args) {
    BankAdapter bank = new BankAdapter(new SandboxBank());
    System.out.println("The same Checkout, with each bank:");
    System.out.println("  " + new Checkout(bank).pay("order-41", 4900));
    System.out.println("  " + new Checkout(new OtherBankAdapter(new OtherBankApi())).pay("order-42", 4900));

    Gateway fake =
        amt -> new Receipt("t-1", amt);
    System.out.println("And with a fake, for tests:");
    System.out.println("  " + new Checkout(fake).pay("order-43", 4900));

    System.out.println("The bank's status code never reaches the caller as a number to check:");
    try {
      new Checkout(bank).pay("order-44", 200_000);
    } catch (PaymentFailed e) {
      System.out.println("  PaymentFailed: " + e.getMessage());
    }
    System.out.println("The bank says $" + bank.sdk.settledTotal() + " settled, the adapter " + bank.settled() + " cents.");
  }
}
