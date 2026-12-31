# Design patterns inside Spring Boot

**All categories** · [Blog post](https://codevx.dev/post/design-patterns-in-spring-boot)

> "Which design patterns does Spring Boot use?" The post answers that, with the question that comes next. This module
> runs the answers, on the Spring Boot version in the root [`pom.xml`](../pom.xml).

## One request, five patterns

[`ShopApp`](src/main/java/dev/codevx/patterns/springboot/ShopApp.java) is a small shop with Spring Security and
Actuator. It sends itself one `GET /orders/7`. That order has a status the enum doesn't know, so the last step throws,
and the stack trace lists every call on the way there. From the repo root, `./mvnw -pl spring-boot spring-boot:run`
prints:

```text
GET /orders/7 answered 500 No enum constant dev.codevx.patterns.springboot.Status.LOST
Its stack trace has 152 calls. The patterns among them, in order:
  ApplicationFilterChain.doFilter               Chain of Responsibility
  OncePerRequestFilter.doFilter                 Template Method
  RequestMappingHandlerAdapter.handleInternal   Adapter
  OrderService$$SpringCGLIB$$0.find             Proxy
  JdbcTemplate.queryForObject                   Facade
```

You can do this in your own app: throw an exception in a repository, and read the stack trace from the bottom up.

## The tests

`./mvnw -pl spring-boot test` runs these:

| Test                                                                                         | What it shows                                                                                                                                       |
| -------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| [`OneRequestTest`](src/test/java/dev/codevx/patterns/springboot/OneRequestTest.java)         | The request above; a filter around an interceptor around a controller; Spring Security's 11 filters; the four adapters of `DispatcherServlet`       |
| [`SpringTest`](src/test/java/dev/codevx/patterns/springboot/SpringTest.java)                 | Singleton, Factory Method (and `BeanFactory` against `FactoryBean`), Builder, Proxy, Decorator, Template Method, Strategy                           |
| [`PitfallsTest`](src/test/java/dev/codevx/patterns/springboot/PitfallsTest.java)             | The pitfalls below: the failure first, then the fix                                                                                                 |
| [`OtherPatternsTest`](src/test/java/dev/codevx/patterns/springboot/OtherPatternsTest.java)   | Abstract Factory, Prototype, Composite, Command, Interpreter, Iterator, Visitor, Memento, Bridge, Flyweight                                         |

More Spring code is in the patterns' own modules:

- [Strategy](../behavioral/strategy): a `Map` with every bean of an interface.
- [Observer](../behavioral/observer): `@EventListener`, and everything that can go wrong with it.
- [Chain of Responsibility](../behavioral/chain-of-responsibility): a filter that stops a request, and one that forgets
  to pass it on.
- [Proxy](../structural/proxy): why a call from the same class skips `@Transactional`.
- [Facade](../structural/facade): `JdbcTemplate` beside raw JDBC.

Two patterns have no test here. Calling `DispatcherServlet` a Mediator is a way to look at it, not something to run. And
Spring has nothing of its own for State: see [State](../behavioral/state).

## Pitfalls

1. **A field in a singleton bean is shared by all requests.** Two of them overlap, and Asha is greeted as Ravi. Fix:
   keep the data of a request in parameters and local variables.
2. **A builder remembers what you set on it.** Two services share one `RestClient.Builder`, and the second one calls
   the server of the first. Fix: inject the builder. Spring Boot gives it prototype scope, so each service gets a new
   one.
3. **A singleton gets its prototype bean only once.** The next customer finds a lamp in the cart. Fix: inject an
   `ObjectProvider<Cart>` and call `getObject()` for every new cart. The scope isn't the Prototype pattern, despite the
   name: it never copies.
4. **An `@EventListener` runs inside the payment.** The email fails, its exception lands in `pay()`, and the payment is
   rolled back. Fix: `@TransactionalEventListener`, which runs after the commit. That one has traps of its own, in
   [Observer](../behavioral/observer).

## Say it in 30 seconds

"It's full of them. Every bean is a singleton, one per container, and a `@Bean` method is a factory method.
`@Transactional`, `@Async` and `@Cacheable` put a proxy in front of my bean. A request goes through a chain of filters,
and an adapter calls my controller. `JdbcTemplate` is a facade over JDBC, and `@EventListener` is Observer. The catch is
the proxy: a call from inside the same class doesn't pass it, so `@Transactional` does nothing there."
