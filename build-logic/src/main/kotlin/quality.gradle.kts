import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone

plugins {
    java
    checkstyle
    jacoco
    id("com.diffplug.spotless")
    id("net.ltgt.errorprone")
}

dependencies {
    "errorprone"("com.google.errorprone:error_prone_core:2.36.0")
    "errorprone"("com.uber.nullaway:nullaway:0.12.3")
    "testImplementation"("com.tngtech.archunit:archunit-junit5:1.3.0")
}

spotless {
    java {
        googleJavaFormat().formatJavadoc(true)
        removeUnusedImports()
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.errorprone {
        check("NullAway", CheckSeverity.ERROR)
        option("NullAway:AnnotatedPackages", "com.ai.loan.origination.system")
    }
}
tasks.named<JavaCompile>("compileTestJava") {
    options.errorprone.disable("NullAway")
}

checkstyle {
    toolVersion = "10.21.1"
    maxWarnings = 0
}

testing {
    suites {
        val test by getting(JvmTestSuite::class) { useJUnitJupiter() }
        register<JvmTestSuite>("integrationTest") {
            useJUnitJupiter()
            dependencies {
                implementation(project())
                implementation("org.springframework.boot:spring-boot-starter-test")
                implementation("org.springframework.boot:spring-boot-testcontainers")
                implementation("org.testcontainers:testcontainers-postgresql")
            }
            targets {
                all { testTask.configure { shouldRunAfter(test) } }
            }
        }
    }
}

tasks.test { finalizedBy(tasks.jacocoTestReport) }
tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(
        testing.suites.named("integrationTest"),
        tasks.jacocoTestCoverageVerification,
    )
}
