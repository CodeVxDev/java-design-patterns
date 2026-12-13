# Adapter

**Structural** · Episode 7 · [Video](https://youtube.com/shorts/Cq3T7n0_M3k) ·
[Blog post](https://codevx.dev/post/adapter-pattern-in-java)

> Wrap a class in one that implements the interface your code expects, and translate every call on the way in and
> on the way out.

## The problem

Your code counts money in cents. The bank's SDK wants dollars as a `double` and answers with a status code, and you
can't change it. Without an adapter, every caller converts for itself
([`before/`](src/main/java/dev/codevx/patterns/adapter/before)):

```java
int code = sdk.makePayment(
    "USD", amt / 100.0);
if (code != 200) {
  throw new PaymentFailed(code);
}
```

One caller forgets the `/ 100.0`. It still compiles, because Java widens a `long` to a `double`, and a $49
subscription is charged $4,900. Switching banks means editing every caller.

## The pattern

```mermaid
classDiagram
  class Gateway {
    <<interface>>
    +charge(amt) Receipt
  }
  class BankAdapter {
    -BankSdk sdk
    +charge(amt) Receipt
  }
  class BankSdk {
    <<interface>>
    +makePayment(currency, dollars) int
  }
  Checkout --> Gateway
  Gateway <|.. BankAdapter
  Gateway <|.. OtherBankAdapter
  BankAdapter o--> BankSdk : cents to dollars, 200 to a Receipt
  OtherBankAdapter o--> OtherBankApi
```

`Checkout` knows `Gateway` and nothing else. The adapter is the only class that knows the bank, so a new bank is one
new adapter, and a test plugs in a one-line fake.

## The code

| Folder                                                                 | What it shows                                                                       | Run                                                                   |
| ---------------------------------------------------------------------- | ----------------------------------------------------------------------------------- | --------------------------------------------------------------------- |
| [`before/`](src/main/java/dev/codevx/patterns/adapter/before)          | The conversion in every caller, and the one that forgot it                          | `java src/main/java/dev/codevx/patterns/adapter/before/Demo.java`     |
| [`handrolled/`](src/main/java/dev/codevx/patterns/adapter/handrolled)  | One `Checkout` with two banks and a fake; money converted both ways                 | `java src/main/java/dev/codevx/patterns/adapter/handrolled/Demo.java` |
| [`jdk/`](src/main/java/dev/codevx/patterns/adapter/jdk)                | `Arrays.asList` over an array, `InputStreamReader` over a stream of bytes           | `java src/main/java/dev/codevx/patterns/adapter/jdk/Demo.java`        |
| [`spring/`](src/main/java/dev/codevx/patterns/adapter/spring)          | An adapter bean per bank, each the only class importing its SDK, picked from a `Map` | `./mvnw -pl structural/adapter spring-boot:run` (from the repo root) |

The Spring demo prints:

```text
The Gateway beans: [bank, otherBank]
pay with bank: Receipt[id=bank-1, amt=4900]
pay with otherBank: Receipt[id=other-1, amt=4900]
pay too much with bank: PaymentFailed, bank answered 402
```

Tests: `./mvnw -pl structural/adapter test` runs
[`HandRolledTest`](src/test/java/dev/codevx/patterns/adapter/HandRolledTest.java),
[`SpringTest`](src/test/java/dev/codevx/patterns/adapter/SpringTest.java) and
[`PitfallsTest`](src/test/java/dev/codevx/patterns/adapter/PitfallsTest.java).

## Pitfalls

Each one is a test in [`PitfallsTest`](src/test/java/dev/codevx/patterns/adapter/PitfallsTest.java): the failure
first, then the fix.

1. **`Arrays.asList` is a view, not a copy.** `set` writes through to the array, and `add` and `remove` throw
   `UnsupportedOperationException`, because an array can't change its length. Fix: copy it,
   `new ArrayList<>(Arrays.asList(array))`.
2. **Casting dollars back to cents loses a cent.** `0.29 * 100` is `28.999999999999996` as a `double`, so
   `(long) (0.29 * 100)` is 28. Fix: `Math.round(dollars * 100)` in the adapter
   ([`BankAdapter.settled()`](src/main/java/dev/codevx/patterns/adapter/handrolled/BankAdapter.java)), and keep
   whole cents everywhere else.
3. **The second adapter breaks a plain `Gateway` injection.** Two beans now match, so a `Gateway gateway` parameter
   fails at startup with `NoUniqueBeanDefinitionException`. Fix: inject `Map<String, Gateway>` and pick by bean name
   ([`Checkout`](src/main/java/dev/codevx/patterns/adapter/spring/Checkout.java)), or mark one `@Primary` if one
   bank is the default.

Not in the tests, but worth saying in an interview:

- **Keep business rules out.** Units, names, formats and errors belong in an adapter. "No charges over $500" doesn't:
  it would disappear with the bank you replace.
- **Don't let the SDK's types leak.** An adapter that returns the bank's response object, or lets its exceptions
  through, has only moved the dependency.
- **`Arrays.asList(new int[] {1, 2})` is a `List<int[]>` with one element.** Generics don't take primitives; use
  `Arrays.stream(array).boxed().toList()`.

## Often confused with

| Pattern   | The question that separates them                                                                                        |
| --------- | ----------------------------------------------------------------------------------------------------------------------- |
| Proxy     | Does the interface change? A proxy keeps it and controls access; an adapter exists to change it.                          |
| Decorator | Does the interface change? A decorator keeps it and adds behaviour; an adapter converts it.                               |
| Facade    | Converting, or simplifying? An adapter fits one class to an interface a caller already expects; a facade is a new, simpler front door to many classes. |
| Bridge    | Fixing after, or designing before? An adapter is retrofitted; a bridge is planned so two sides can vary independently.    |

## Interview questions

- **Where is it in the JDK?** `Arrays.asList` (an array as a `List`), `InputStreamReader` (bytes as characters),
  `OutputStreamWriter`, `Collections.list` (an `Enumeration` copied into a list).
- **Where is it in Spring?** MVC's `HandlerAdapter`: `DispatcherServlet` calls one interface, and an adapter for each
  kind of handler calls your `@GetMapping` method or an old `Controller`.
- **Why does `Arrays.asList(array).add(x)` throw?** It's an adapter over the array, and an array can't grow.
- **Class adapter or object adapter?** A class adapter extends the adapted class; an object adapter holds it. Hold
  it: Java has one superclass, a `final` SDK class can't be extended, and extending exposes the SDK's methods to
  callers.
- **You wrap a bank's SDK in a class that matches your payment interface. Proxy or Adapter?** Adapter: a proxy keeps
  the interface, and this one changes it.
- **The trap:** placing an order means calling stock, payment, shipping, invoicing and email, in exactly that order,
  and you hide all five behind one method. Is that an Adapter? **No:** no caller expected an interface that had to be
  matched. You made a new, simpler front door to several parts. That's a Facade (episode 8).

## Say it in 30 seconds

"An adapter lets two things that already exist work together when their interfaces don't match. It implements the
interface my code expects, holds the other class inside, and translates calls and results. I use it to keep a
third-party SDK in one class: my checkout calls `charge` in cents, and only the adapter knows the bank wants dollars
and returns status codes. Switching banks is a new adapter, and tests use a fake. The JDK has them too:
`Arrays.asList` is an adapter over an array, which is why adding to it throws."

## Spot it in LLD interviews

Two things that already exist, don't fit, and can't be changed: payment gateways (each bank's SDK), notification
services (several SMS providers), legacy systems (a JSON API over an old SOAP service), maps and routing (a map
provider's SDK), file storage (local disk or a cloud bucket), logging libraries. If you own both sides, change one of
them instead.
