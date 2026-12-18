package com.ai.loan.origination.system.property;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point for the Property Service Spring Boot application. */
@SpringBootApplication(scanBasePackages = "com.ai.loan.origination.system")
public class PropertyServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(PropertyServiceApplication.class, args);
  }
}
