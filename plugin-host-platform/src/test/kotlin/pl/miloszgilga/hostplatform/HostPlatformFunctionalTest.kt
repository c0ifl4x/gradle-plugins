package pl.miloszgilga.hostplatform

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class HostPlatformFunctionalTest {
  @TempDir
  lateinit var testProjectDir: File

  @BeforeEach
  fun setupTestProject() {
    listOf("native-macos-x64", "native-linux", "native-arm64").forEach { moduleName ->
      File(testProjectDir, moduleName).apply {
        mkdirs()
        File(this, "build.gradle.kts").writeText("""plugins { `java-library` }""")
      }
    }

    copyFixture("fixtures/basic-project/settings.gradle.kts.txt", "settings.gradle.kts")
    copyFixture("fixtures/basic-project/build.gradle.kts.txt", "build.gradle.kts")
  }

  @Test
  fun `on block adds macOS x86_64 dependency only when running on macOS x86_64`() {
    // given
    val runner = createRunner(
      "dependencies",
      "--configuration",
      "runtimeClasspath",
      "-PhostPlatform.osName=Mac OS X",
      "-PhostPlatform.osArch=x86_64",
      "--configuration-cache",
    )

    // when
    val result = runner.build()

    // then
    assertEquals(TaskOutcome.SUCCESS, result.task(":dependencies")?.outcome)
    assertTrue(result.output.contains(":native-macos-x64"))
    assertFalse(result.output.contains(":native-linux"))
    assertFalse(result.output.contains(":native-arm64"))
  }

  @Test
  fun `onOs and onArch combine dependencies for Linux ARM64`() {
    // given
    val runner = createRunner(
      "dependencies",
      "--configuration",
      "runtimeClasspath",
      "-PhostPlatform.osName=Linux",
      "-PhostPlatform.osArch=aarch64",
      "--configuration-cache",
    )

    // when
    val result = runner.build()

    // then
    assertEquals(TaskOutcome.SUCCESS, result.task(":dependencies")?.outcome)
    assertTrue(result.output.contains(":native-linux"))
    assertTrue(result.output.contains(":native-arm64"))
    assertFalse(result.output.contains(":native-macos-x86_64"))
  }

  @Test
  fun `direct property access exposes HostPlatform and reuses configuration cache`() {
    // given
    val runner = createRunner(
      "printPlatformInfo",
      "-PhostPlatform.osName=Windows 11",
      "-PhostPlatform.osArch=amd64",
      "--configuration-cache",
    )

    // when
    val firstRun = runner.build()
    val secondRun = runner.build()

    // then
    assertEquals(TaskOutcome.SUCCESS, firstRun.task(":printPlatformInfo")?.outcome)
    assertTrue(firstRun.output.contains("RESOLVED_PLATFORM=WINDOWS_X86_64"))
    assertTrue(firstRun.output.contains("RESOLVED_CLASSIFIER=windows_amd64"))

    assertEquals(TaskOutcome.SUCCESS, secondRun.task(":printPlatformInfo")?.outcome)
    assertTrue(
      secondRun.output.contains("Configuration cache entry reused") ||
        secondRun.output.contains("Reusing configuration cache")
    )
  }

  private fun createRunner(vararg arguments: String): GradleRunner = GradleRunner.create()
    .withProjectDir(testProjectDir)
    .withPluginClasspath()
    .withArguments(*arguments)

  private fun copyFixture(resourcePath: String, targetRelativePath: String) {
    val stream = requireNotNull(javaClass.classLoader.getResourceAsStream(resourcePath)) {
      "Missing test resource: $resourcePath"
    }
    val targetFile = File(testProjectDir, targetRelativePath).apply {
      parentFile?.mkdirs()
    }
    stream.use { input ->
      targetFile.outputStream().use { output -> input.copyTo(output) }
    }
  }
}
