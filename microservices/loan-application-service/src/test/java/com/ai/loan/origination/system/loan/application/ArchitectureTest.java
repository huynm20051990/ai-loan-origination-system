package com.ai.loan.origination.system.loan.application;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * ArchUnit tests enforcing hexagonal (ports and adapters) architecture boundaries.
 *
 * <p>Mirrors the layer-boundary rules defined in {@code .claude/rules/hexagonal/}.
 */
@AnalyzeClasses(packages = ArchitectureTest.BASE_PACKAGE)
class ArchitectureTest {

  static final String BASE_PACKAGE = "com.ai.loan.origination.system.loan.application";

  /**
   * Domain must be pure Java — no Spring, no JPA.
   *
   * <p>{@code jakarta.annotation} (e.g. {@code @Nullable}) is intentionally excluded from this ban:
   * it is a lightweight metadata-only package with no framework coupling, and NullAway requires it
   * to reason about nullability. The written rule in {@code
   * .claude/rules/hexagonal/domain-rules.md} bans {@code jakarta.persistence} and {@code
   * org.springframework} only.
   */
  @ArchTest
  static final ArchRule DOMAIN_MUST_NOT_IMPORT_SPRING_OR_JPA =
      noClasses()
          .that()
          .resideInAPackage(BASE_PACKAGE + ".domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("org.springframework..", "jakarta.persistence..");

  /** Domain must not import the application or infrastructure layers. */
  @ArchTest
  static final ArchRule DOMAIN_MUST_NOT_IMPORT_APPLICATION =
      noClasses()
          .that()
          .resideInAPackage(BASE_PACKAGE + ".domain..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage(BASE_PACKAGE + ".application..");

  /** Application layer must not couple to infrastructure packages. */
  @ArchTest
  static final ArchRule APPLICATION_MUST_NOT_IMPORT_INFRASTRUCTURE =
      noClasses()
          .that()
          .resideInAPackage(BASE_PACKAGE + ".application..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage(BASE_PACKAGE + ".infrastructure..");

  /**
   * Application layer must not import web or persistence frameworks — it must be testable without a
   * Spring context.
   *
   * <p>{@code jakarta.annotation} is intentionally excluded — see {@link
   * #DOMAIN_MUST_NOT_IMPORT_SPRING_OR_JPA} for the rationale.
   */
  @ArchTest
  static final ArchRule APPLICATION_MUST_NOT_IMPORT_FRAMEWORKS =
      noClasses()
          .that()
          .resideInAPackage(BASE_PACKAGE + ".application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework.web..", "jakarta.servlet..", "jakarta.persistence..");

  /**
   * JPA entities must not leak outside the persistence adapter — only
   * infrastructure.output.persistence may hold or reference @Entity classes.
   */
  @ArchTest
  static final ArchRule JPA_MUST_NOT_LEAK_OUT_OF_PERSISTENCE =
      noClasses()
          .that()
          .resideOutsideOfPackage(BASE_PACKAGE + ".infrastructure.output.persistence..")
          .should()
          .dependOnClassesThat()
          .areAnnotatedWith("jakarta.persistence.Entity");
}
