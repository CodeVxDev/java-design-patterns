package dev.codevx.patterns.adapter.before;

// Run without a build: java src/main/java/dev/codevx/patterns/adapter/before/Demo.java
public class Demo {
  public static void main(String[] args) {
    BankSdk sdk = new SandboxBank();
    Receipts receipts = new Receipts();
    System.out.println("Checkout converts 4900 cents to dollars:");
    new Checkout(sdk, receipts).pay("order-41", 4900);
    System.out.println("Subscriptions forgot to, and it compiles:");
    new Subscriptions(sdk, receipts).renew("sub-7", 4900);
    System.out.println("Every caller repeats the conversion, and a new bank means editing them all.");
  }
}
