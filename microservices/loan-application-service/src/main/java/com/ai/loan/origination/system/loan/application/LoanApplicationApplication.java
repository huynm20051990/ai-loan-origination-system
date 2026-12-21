package com.ai.loan.origination.system.loan.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point for the Loan Application Service. */
@SpringBootApplication(scanBasePackages = "com.ai.loan.origination.system")
public class LoanApplicationApplication {

  public static void main(String[] args) {
    SpringApplication.run(LoanApplicationApplication.class, args);
  }
}
