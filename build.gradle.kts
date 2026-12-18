// Root build file — shared lifecycle tasks only.
// Module-specific config lives in each subproject's build.gradle.kts.

tasks.register("installGitHooks") {
    description = "Installs the pre-commit git hook that runs ./check.sh before every commit."
    group = "verification"
    doLast {
        val hooksDir = rootProject.file(".git/hooks")
        if (!hooksDir.exists()) {
            logger.warn("No .git/hooks directory found — skipping hook installation.")
            return@doLast
        }
        val hook = hooksDir.resolve("pre-commit")
        hook.writeText(
            """
            #!/usr/bin/env bash
            # Installed by ./gradlew installGitHooks — re-run to update.
            cd "${'$'}(git rev-parse --show-toplevel)"
            ./check.sh
            """.trimIndent() + "\n"
        )
        hook.setExecutable(true)
        logger.lifecycle("pre-commit hook installed at ${hook.absolutePath}")
    }
}

// Auto-install the hook whenever the project is built so new checkouts stay current.
gradle.projectsEvaluated {
    tasks.findByPath(":microservices:property-service:classes")
        ?.finalizedBy(tasks.named("installGitHooks"))
}
