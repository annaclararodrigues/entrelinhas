package com.entrelinhas.shared.security;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

import com.entrelinhas.shared.config.ClockConfig;

/**
 * For @WebMvcTest slices: loads the real security rules instead of Spring Boot's default
 * (everything protected with HTTP Basic), so slice tests see the same public and
 * protected routes as the running app.
 */
@TestConfiguration(proxyBeanMethods = false)
@Import({ SecurityConfig.class, ProblemDetailsSecurityHandler.class, JwtConfig.class, ClockConfig.class })
public class SecurityTestConfig {

}
