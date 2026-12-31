package dev.codevx.patterns.springboot;

import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.annotation.EnableAsync;

/** Decorator: Spring Boot wraps every @Async task with this bean, so its log lines keep the trace id. */
@Configuration
@EnableAsync
public class AsyncConfig {

  @Bean
  TaskDecorator traceId() {
    return task -> {
      String id = MDC.get("trace");
      return () -> {
        MDC.put("trace", id);
        try {
          task.run();
        } finally {
          MDC.clear();
        }
      };
    };
  }
}
