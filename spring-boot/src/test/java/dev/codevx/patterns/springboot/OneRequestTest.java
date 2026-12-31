package dev.codevx.patterns.springboot;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerAdapter;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Real requests to a real web server, to see what each of them goes through. */
@SpringBootTest(classes = ShopApp.class, webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(OneRequestTest.Steps.class)
@DisplayName("One request through Spring Boot")
class OneRequestTest {

  @LocalServerPort int port;
  @Autowired LastFailure failure;
  @Autowired Steps steps;

  @BeforeEach
  void forget() {
    steps.seen.clear();
  }

  @Test
  @DisplayName("GET /orders/7 fails at its last step, and its stack trace shows five patterns on the way there")
  void fivePatternsInOneRequest() {
    assertThat(get("/orders/7", "key")).isEqualTo(500);

    assertThat(failure.calls()).containsSubsequence(
        "ApplicationFilterChain.doFilter", // Chain of Responsibility
        "OncePerRequestFilter.doFilter", // Template Method
        "DispatcherServlet.doDispatch", // Front Controller: a pattern, but not one of the 23
        "RequestMappingHandlerAdapter.handleInternal", // Adapter
        "OrderController.find",
        "OrderService$$SpringCGLIB$$0.find", // Proxy
        "OrderService.find",
        "JdbcTemplate.queryForObject", // Facade
        "OrderRepository.toOrder");
  }

  @Test
  @DisplayName("A filter runs around Spring MVC; an interceptor runs inside it, and knows which method comes next")
  void filterThenInterceptorThenController() {
    assertThat(get("/ping", "key")).isEqualTo(204);

    assertThat(steps.seen).containsExactly(
        "filter in", "interceptor preHandle", "controller", "interceptor afterCompletion", "filter out");
    assertThat(steps.nextMethod).isEqualTo("ping");
  }

  @Test
  @DisplayName("Both can stop a request: the filter before Spring MVC, the interceptor before the controller")
  void bothCanStopIt() {
    assertThat(get("/ping", null)).isEqualTo(401); // ApiKeyFilter
    assertThat(steps.seen).doesNotContain("interceptor preHandle", "controller");

    get("/ping?stop", "key");
    assertThat(steps.seen).contains("interceptor preHandle").doesNotContain("controller");
  }

  @Test
  @DisplayName("Spring Security is a chain of its own: one rule makes 11 filters, and the last one checks it")
  void securityIsAChainToo(@Autowired SecurityFilterChain security) {
    assertThat(security.getFilters()).hasSize(11).last().isInstanceOf(AuthorizationFilter.class);
  }

  @Test
  @DisplayName("DispatcherServlet starts with four adapters, one for each kind of handler")
  void fourHandlerAdapters(@Autowired List<HandlerAdapter> adapters) {
    assertThat(adapters).extracting(adapter -> adapter.getClass().getSimpleName()).containsExactlyInAnyOrder(
        "RequestMappingHandlerAdapter", // your @GetMapping methods
        "HandlerFunctionAdapter", // functional routes
        "HttpRequestHandlerAdapter", // static files
        "SimpleControllerHandlerAdapter"); // the old Controller interface
  }

  /** Sends the request and returns the status. */
  private int get(String path, String key) {
    return RestClient.create("http://localhost:" + port).get().uri(path)
        .headers(headers -> {
          if (key != null) {
            headers.set("X-Key", key);
          }
        })
        .exchange((req, res) -> res.getStatusCode().value());
  }

  /** Test-only: a filter, an interceptor and a controller that write down when they run. */
  @RestController
  static class Steps extends OncePerRequestFilter implements HandlerInterceptor, WebMvcConfigurer {
    final List<String> seen = new CopyOnWriteArrayList<>();
    volatile String nextMethod;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain next)
        throws ServletException, IOException {
      seen.add("filter in");
      next.doFilter(req, res);
      seen.add("filter out");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
      registry.addInterceptor(this);
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
      seen.add("interceptor preHandle");
      nextMethod = ((HandlerMethod) handler).getMethod().getName();
      return req.getParameter("stop") == null;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception e) {
      seen.add("interceptor afterCompletion");
    }

    /** No body, so the answer isn't sent before the filter is done. */
    @GetMapping("/ping")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void ping() {
      seen.add("controller");
    }
  }
}
