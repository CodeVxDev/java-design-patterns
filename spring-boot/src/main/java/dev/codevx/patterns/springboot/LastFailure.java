package dev.codevx.patterns.springboot;

import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Answers 500 and keeps the exception, so the demo and the test can read its stack trace. */
@RestControllerAdvice
public class LastFailure {
  private volatile Throwable error;

  @ExceptionHandler
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  String on(IllegalArgumentException e) {
    error = e;
    return e.getMessage();
  }

  /** Every call as "Class.method". A stack trace starts at the failure; this starts at the web server. */
  public List<String> calls() {
    return Arrays.stream(error.getStackTrace())
        .map(call -> call.getClassName().replaceAll(".*\\.", "") + "." + call.getMethodName())
        .toList()
        .reversed();
  }
}
