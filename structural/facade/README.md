# Facade

**Structural** · Episode 8 · [Blog post](https://codevx.dev/post/facade-pattern-in-java)

> Put one simple method in front of several parts that are used together, so callers don't have to know the parts,
> the steps or their order.

## The problem

Placing an order takes five calls in a fixed order. Without a facade every caller makes them itself, and the copies
drift apart ([`before/`](src/main/java/dev/codevx/patterns/facade/before)):

```java
// in the mobile API
var pay = payment.charge(cart);
stock.reserve(cart);
var ship = courier.book(cart);
email.confirm(cart, ship);
```

This copy charges the card before it checks the stock, and it never creates the invoice. It compiles, and the first
customer to order a sold-out item pays for nothing.

## The pattern

```mermaid
classDiagram
  class OrderFacade {
    +placeOrder(cart)
  }
  WebController --> OrderFacade
  MobileApi --> OrderFacade
  AdminTool --> OrderFacade
  OrderFacade o--> Stock : 1 reserve
  OrderFacade o--> Payments : 2 charge
  OrderFacade o--> Courier : 3 book
  OrderFacade o--> Invoices : 4 create
  OrderFacade o--> Email : 5 confirm
```

`OrderFacade` knows the five parts and their order; a caller knows one method. No arrow points back: the parts don't
know the facade exists, and a caller that needs only one of them can still use it directly.

## The code

| Folder                                                               | What it shows                                                                                  | Run                                                                  |
| -------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- | -------------------------------------------------------------------- |
| [`before/`](src/main/java/dev/codevx/patterns/facade/before)         | Five calls in every caller, and the copy that drifted                                          | `java src/main/java/dev/codevx/patterns/facade/before/Demo.java`     |
| [`handrolled/`](src/main/java/dev/codevx/patterns/facade/handrolled) | One `placeOrder()` for every caller; the parts still work on their own                         | `java src/main/java/dev/codevx/patterns/facade/handrolled/Demo.java` |
| [`spring/`](src/main/java/dev/codevx/patterns/facade/spring)         | The facade as an `OrderService`, with what happens when a step fails; raw JDBC beside `JdbcTemplate` | `./mvnw -pl structural/facade spring-boot:run` (from the repo root)  |

The Spring demo prints:

```text
at the start: stock 3, taken 0, invoices 0
placed: stock 2, taken 4900, invoices 1
card declined: stock 2, taken 4900, invoices 1
no courier goes to Atlantis: stock 2, taken 4900, invoices 1
invoices counted by hand: 1
and through JdbcTemplate: 1
```

Tests: `./mvnw -pl structural/facade test` runs
[`HandRolledTest`](src/test/java/dev/codevx/patterns/facade/HandRolledTest.java),
[`SpringTest`](src/test/java/dev/codevx/patterns/facade/SpringTest.java) and
[`PitfallsTest`](src/test/java/dev/codevx/patterns/facade/PitfallsTest.java).

## Pitfalls

Each one is a test in [`PitfallsTest`](src/test/java/dev/codevx/patterns/facade/PitfallsTest.java): the failure
first, then the fix.

1. **A facade isn't a transaction.** The card is declined after the stock was reserved, and the item stays reserved
   for an order that doesn't exist. Fix: `@Transactional` on the facade's method
   ([`OrderService`](src/main/java/dev/codevx/patterns/facade/spring/OrderService.java)). `OrderFailed` is unchecked
   on purpose: by default, a checked exception doesn't roll back.
2. **The transaction can't undo the charge.** The courier says no after the card was charged: the rows roll back, but
   the bank isn't in your database and keeps the money. Fix: undo it with a call of its own, `payment.refund(pay)`,
   then rethrow.
3. **A business rule in the facade is missed by everyone who doesn't come through it.** A VIP discount in
   `placeOrder()` never reaches the monthly renewal, which only charges. Fix: put the rule in the part that owns it
   ([`Payments`](src/main/java/dev/codevx/patterns/facade/handrolled/Payments.java)). The facade decides the order of
   the calls, and nothing else.
4. **`queryForObject` doesn't return null for a missing row.** `JdbcTemplate` throws `EmptyResultDataAccessException`.
   Fix: when the row may be missing, use `JdbcClient`'s `query(Long.class).optional()`.

Not in the tests, but worth saying in an interview:

- **Don't lock the parts away.** A facade is a shortcut for the common case, not a wall: the admin tool that sends one
  invoice again should still reach `Invoices`.
- **One facade per job.** An `AppFacade` with forty methods is a god class with a nicer name.
- **One class behind it isn't a facade.** It's a wrapper: an adapter if it changes the interface, a proxy or a
  decorator if it keeps it.
- **A slow bank holds a database connection**, because the charge runs inside the transaction here. Under load, split
  it: reserve and commit, charge, then confirm or release.
- **Send the email after the commit**, or a failed commit confirms an order that isn't there: pitfall 4 of
  [Observer](../../behavioral/observer).

## Often confused with

| Pattern         | The question that separates them                                                                                         |
| --------------- | ------------------------------------------------------------------------------------------------------------------------ |
| Adapter         | Converting, or simplifying? An adapter fits one class to an interface a caller already expects; a facade is a new, simpler way into several classes, and converts nothing. |
| Mediator        | Do the parts know the one in the middle? A facade's parts don't. A mediator's parts report to it, and it tells them what to do next. |
| Proxy           | One object, or many? A proxy stands in for one, with the same interface. A facade stands in front of many, with its own. |
| Template Method | From inside, or from outside? `JdbcTemplate` is both: inside, it fixes the steps and takes the one that varies as a callback; from outside, it's one call in front of JDBC. |

## Interview questions

- **Where is it in Spring?** `JdbcTemplate` in front of `Connection`, `PreparedStatement` and `ResultSet`; `RestClient`;
  and your own `@Service` classes, when they only order calls to other beans.
- **Where is it in the JDK?** `java.nio.file.Files`: `readString(path)` opens, reads, decodes and closes.
- **What does the F in SLF4J stand for?** Facade: Simple Logging Facade for Java. Your code calls one API, and Logback
  or Log4j 2 does the logging behind it.
- **Does a facade stop anyone from using the parts?** No. It hides them from callers that don't care, and they stay
  usable on their own.
- **You hide five calls behind one method. Is that an Adapter?** No: nothing gets converted. No caller expected an
  interface that had to be matched; you gave them a simpler one.
- **The trap:** behind your facade, payment fails, so it tells stock to release the items, and stock tells email to say
  sorry. To untangle that, they all report to one coordinator. Is that still a Facade? **No:** a facade's parts don't
  know it exists. Here the parts report to the coordinator, and it tells each of them what to do next. That's a
  Mediator (episode 9).

## Say it in 30 seconds

"A facade is one class with a simple method in front of several parts that are used together. Placing an order means
stock, payment, courier, invoice and email, in that order, and I don't want the web, the mobile API and the admin tool
to each know that. They call `placeOrder`, and only the facade knows the steps. The parts don't change, and don't know
it exists. In Spring it's usually the order service: it decides the order of the calls and holds the transaction, and
the business rules stay in the parts, or it turns into a god class. `JdbcTemplate` is one I use every day."

## Spot it in LLD interviews

One request that sets off several steps, for more than one kind of caller: placing an order (stock, payment, shipping,
invoice, email), booking a trip (flight, hotel, cab), a smart home scene (lights, locks, thermostat), uploading a video
(transcode, thumbnail, notify), a food delivery order (restaurant, payment, rider), a bank transfer (balance, ledger,
receipt). With one caller, a private method is enough.
