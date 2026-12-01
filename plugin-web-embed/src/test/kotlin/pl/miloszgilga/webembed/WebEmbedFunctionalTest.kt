package pl.miloszgilga.webembed

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class WebEmbedFunctionalTest {
  @TempDir
  lateinit var projectDir: File

  @Test
  fun `automatically wires sibling ui buildWeb task to server processResources`() {
    // given
    setupSiblingWiringProject(serverFixture = "fixtures/sibling-wiring/server-default.gradle.kts.txt")

    // when
    val result = createRunner(":service:server:processResources", "--dry-run").build()

    // then
    assertTrue(result.output.contains(":service:ui:yarnInstall SKIPPED"))
    assertTrue(result.output.contains(":service:ui:buildWeb SKIPPED"))
    assertTrue(result.output.contains(":service:server:processResources SKIPPED"))
  }

  @Test
  fun `skips sibling ui wiring when autoWireSiblingUi is disabled`() {
    // given
    setupSiblingWiringProject(serverFixture = "fixtures/sibling-wiring/server-no-autowire.gradle.kts.txt")

    // when
    val result = createRunner(":service:server:processResources", "--dry-run").build()

    // then
    assertFalse(result.output.contains(":service:ui:buildWeb"))
    assertTrue(result.output.contains(":service:server:processResources SKIPPED"))
  }

  @Test
  fun `embeds frontend artifacts into custom targetDir for explicit uiProject`() {
    // given
    setupExplicitUiProject(backendFixture = "fixtures/explicit-ui/backend-target-dir.gradle.kts.txt")

    // when
    val result = createRunner(":backend:processResources").build()

    // then
    assertEquals(TaskOutcome.SUCCESS, result.task(":custom-ui:fakeBuildWeb")?.outcome)
    assertEquals(TaskOutcome.SUCCESS, result.task(":backend:processResources")?.outcome)

    val embeddedIndex = projectDir.resolve("backend/build/resources/main/static/admin/index.html")
    assertTrue(embeddedIndex.exists())
    assertEquals("<h1>Hello HTML</h1>", embeddedIndex.readText())
  }

  @Test
  fun `skips ui build and embedding when skipWebEmbed project property is passed`() {
    // given
    setupSiblingWiringProject(serverFixture = "fixtures/sibling-wiring/server-default.gradle.kts.txt")

    // when
    val result = createRunner(":service:server:processResources", "-PskipWebEmbed", "--dry-run").build()

    // then
    assertFalse(result.output.contains(":service:ui:yarnInstall"))
    assertFalse(result.output.contains(":service:ui:buildWeb"))
    assertTrue(result.output.contains(":service:server:processResources SKIPPED"))
  }

  @Test
  fun `skips ui build and embedding when skip is enabled in extension DSL`() {
    // given
    setupExplicitUiProject(backendFixture = "fixtures/explicit-ui/backend-skip.gradle.kts.txt")

    // when
    val result = createRunner(":backend:processResources").build()

    // then
    assertNull(result.task(":custom-ui:fakeBuildWeb"))
    assertEquals(TaskOutcome.NO_SOURCE, result.task(":backend:processResources")?.outcome)
    assertFalse(projectDir.resolve("backend/build/resources/main/webapp/index.html").exists())
  }

  private fun setupSiblingWiringProject(serverFixture: String) {
    copyFixture("fixtures/sibling-wiring/settings.gradle.kts.txt", "settings.gradle.kts")
    copyFixture("fixtures/sibling-wiring/ui-build.gradle.kts.txt", "service/ui/build.gradle.kts")
    copyFixture(serverFixture, "service/server/build.gradle.kts")
  }

  private fun setupExplicitUiProject(backendFixture: String) {
    copyFixture("fixtures/explicit-ui/settings.gradle.kts.txt", "settings.gradle.kts")
    copyFixture("fixtures/explicit-ui/custom-ui.gradle.kts.txt", "custom-ui/build.gradle.kts")
    copyFixture(backendFixture, "backend/build.gradle.kts")
  }

  private fun createRunner(vararg arguments: String): GradleRunner = GradleRunner.create()
    .withProjectDir(projectDir)
    .withPluginClasspath()
    .withArguments(*arguments)

  private fun copyFixture(resourcePath: String, targetRelativePath: String) {
    val stream = requireNotNull(javaClass.classLoader.getResourceAsStream(resourcePath)) {
      "Missing test resource: $resourcePath"
    }
    val targetFile = projectDir.resolve(targetRelativePath).apply {
      parentFile?.mkdirs()
    }
    stream.use { input ->
      targetFile.outputStream().use { output -> input.copyTo(output) }
    }
  }
}
