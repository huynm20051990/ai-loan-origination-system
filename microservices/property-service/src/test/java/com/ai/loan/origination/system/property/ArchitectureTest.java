package com.ai.loan.origination.system.property;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * ArchUnit tests enforcing layered architecture boundaries.
 *
 * <p>Mirrors the layer-boundary rules defined in {@code .claude/rules/layered/}.
 */
@AnalyzeClasses(packages = ArchitectureTest.BASE_PACKAGE)
class ArchitectureTest {

  static final String BASE_PACKAGE = "com.ai.loan.origination.system.property";

  /**
   * Controllers may call services; services may call repositories; nobody calls controllers. Model
   * is shared across all layers but only accessed downward.
   */
  @ArchTest
  static final ArchRule LAYER_DEPENDENCIES =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .layer("Controller")
          .definedBy(BASE_PACKAGE + ".controller..")
          .layer("Service")
          .definedBy(BASE_PACKAGE + ".service..")
          .layer("Model")
          .definedBy(BASE_PACKAGE + ".model..")
          .layer("Repository")
          .definedBy(BASE_PACKAGE + ".repository..")
          .whereLayer("Controller")
          .mayNotBeAccessedByAnyLayer()
          .whereLayer("Service")
          .mayOnlyBeAccessedByLayers("Controller")
          .whereLayer("Model")
          .mayOnlyBeAccessedByLayers("Controller", "Service", "Repository")
          .whereLayer("Repository")
          .mayOnlyBeAccessedByLayers("Service");

  /** Service layer must not import web or servlet types — it must be testable with plain JUnit. */
  @ArchTest
  static final ArchRule SERVICE_MUST_NOT_IMPORT_WEB =
      noClasses()
          .that()
          .resideInAPackage(BASE_PACKAGE + ".service..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("jakarta.servlet..", "org.springframework.web..");

  /** Controller layer must not import JPA types — persistence is the repository's concern. */
  @ArchTest
  static final ArchRule CONTROLLER_MUST_NOT_IMPORT_JPA =
      noClasses()
          .that()
          .resideInAPackage(BASE_PACKAGE + ".controller..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("jakarta.persistence..", "org.springframework.data.jpa..");
}
