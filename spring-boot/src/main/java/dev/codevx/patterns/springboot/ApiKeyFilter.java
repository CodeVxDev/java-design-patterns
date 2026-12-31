package dev.codevx.patterns.springboot;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Two patterns in one class. Chain of Responsibility: it decides whether the request goes on to the next
 * filter. Template Method: OncePerRequestFilter keeps doFilter for itself and leaves this one step to you.
 */
@Component
public class ApiKeyFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain next)
      throws ServletException, IOException {
    var key = req.getHeader("X-Key");
    if (key == null) {
      res.setStatus(401);
      return; // it stops here
    }
    next.doFilter(req, res);
  }
}
