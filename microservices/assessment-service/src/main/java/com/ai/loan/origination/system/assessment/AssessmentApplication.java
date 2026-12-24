package com.ai.loan.origination.system.assessment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point for the Assessment Service Spring Boot application. */
@SpringBootApplication(scanBasePackages = "com.ai.loan.origination.system")
public class AssessmentApplication {

  public static void main(String[] args) {
    SpringApplication.run(AssessmentApplication.class, args);
  }
}
