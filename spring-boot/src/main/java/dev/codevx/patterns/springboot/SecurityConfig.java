package dev.codevx.patterns.springboot;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * One rule is enough for Spring Security to build a chain of 11 filters. The rule lets everyone in, because here
 * ApiKeyFilter does the check.
 */
@Configuration
public class SecurityConfig {

  @Bean
  SecurityFilterChain security(HttpSecurity http) {
    return http.authorizeHttpRequests(rule -> rule.anyRequest().permitAll()).build();
  }
}
