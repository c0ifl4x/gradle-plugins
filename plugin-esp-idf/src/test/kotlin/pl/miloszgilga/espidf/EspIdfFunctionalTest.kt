package pl.miloszgilga.espidf

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class EspIdfFunctionalTest {
  @TempDir
  lateinit var testProjectDir: File

  @TempDir
  lateinit var mockBinDir: File

  private lateinit var customEnv: MutableMap<String, String>

  @BeforeEach
  fun setupMockEnvironment() {
    copyFixture("fixtures/mock-bin/idf.py", File(mockBinDir, "idf.py")).setExecutable(true)
    copyFixture("fixtures/mock-bin/idf.py.bat", File(mockBinDir, "idf.py.bat"))
    copyFixture("fixtures/mock-bin/export.bat", File(mockBinDir, "export.bat"))

    copyFixture("fixtures/single-project/settings.gradle.kts.txt", File(testProjectDir, "settings.gradle.kts"))
    copyFixture("fixtures/single-project/build.gradle.kts.txt", File(testProjectDir, "build.gradle.kts"))
    copyFixture("fixtures/single-project/main/main.c", File(testProjectDir, "main/main.c"))

    customEnv = System.getenv().toMutableMap().apply {
      val pathKey = keys.firstOrNull { it.equals("PATH", ignoreCase = true) } ?: "PATH"
      val existingPath = get(pathKey).orEmpty()
      put(pathKey, "${mockBinDir.absolutePath}${File.pathSeparator}$existingPath")
      put("IDF_PATH", mockBinDir.absolutePath)
    }
  }

  @Test
  fun `setChip and buildFirmware execute idf commands with configured properties`() {
    // given
    val runner = createRunner("setChip", "buildFirmware", "--configuration-cache")

    // when
    val result = runner.build()

    // then
    assertEquals(TaskOutcome.SUCCESS, result.task(":setChip")?.outcome)
    assertEquals(TaskOutcome.SUCCESS, result.task(":buildFirmware")?.outcome)
    assertTrue(result.output.contains("MOCK_IDF_CALLED_WITH: set-target esp32s3"))
    assertTrue(result.output.contains("MOCK_IDF_CALLED_WITH: -DCMD_APP_VER=2.1.0-test build"))
  }

  @Test
  fun `buildFirmware supports incremental build and configuration cache reuse`() {
    // given
    val runner = createRunner("buildFirmware", "--configuration-cache")

    // when
    val firstRun = runner.build()
    val secondRun = runner.build()

    // then
    assertEquals(TaskOutcome.SUCCESS, firstRun.task(":buildFirmware")?.outcome)
    assertEquals(TaskOutcome.UP_TO_DATE, secondRun.task(":buildFirmware")?.outcome)
    assertTrue(
      secondRun.output.contains("Configuration cache entry reused") ||
        secondRun.output.contains("Reusing configuration cache")
    )
  }

  @Test
  fun `espIdfComponents resolves shared module paths and invalidates cache on component change`() {
    // given
    File(testProjectDir, "build.gradle.kts").delete()
    val vendorDir = File(testProjectDir, "vendor-components").apply { mkdirs() }
    val commonDir = File(testProjectDir, "common-components")

    copyFixture("fixtures/monorepo-project/settings.gradle.kts.txt", File(testProjectDir, "settings.gradle.kts"))
    copyFixture(
      "fixtures/monorepo-project/common-components/build.gradle.kts.txt",
      File(commonDir, "build.gradle.kts")
    )
    val sharedComponentFile = copyFixture(
      "fixtures/monorepo-project/common-components/example_component/example_component.c",
      File(commonDir, "example_component/example_component.c")
    )
    copyFixture("fixtures/monorepo-project/app/build.gradle.kts.txt", File(testProjectDir, "app/build.gradle.kts"))
    copyFixture("fixtures/monorepo-project/app/main/main.c", File(testProjectDir, "app/main/main.c"))

    val runner = createRunner(":app:buildFirmware", "--configuration-cache")

    // when - first build
    val firstRun = runner.build()

    // then - both Gradle module and manual extraComponentDirs are passed to CMake
    val expectedCommonPath = commonDir.canonicalPath.replace('\\', '/')
    val expectedVendorPath = vendorDir.canonicalPath.replace('\\', '/')
    assertEquals(TaskOutcome.SUCCESS, firstRun.task(":app:buildFirmware")?.outcome)
    assertTrue(
      firstRun.output.contains(
        "MOCK_IDF_CALLED_WITH: -DEXTRA_COMPONENT_DIRS=$expectedVendorPath;$expectedCommonPath -DCMD_APP_VER=1.0.0 build"
      ) || firstRun.output.contains(
        "MOCK_IDF_CALLED_WITH: -DEXTRA_COMPONENT_DIRS=$expectedCommonPath;$expectedVendorPath -DCMD_APP_VER=1.0.0 build"
      )
    )

    // when - second build without changes
    val secondRun = runner.build()
    assertEquals(TaskOutcome.UP_TO_DATE, secondRun.task(":app:buildFirmware")?.outcome)

    // when - third build after modifying file in shared component module
    sharedComponentFile.writeText("void example_component_init(void) { int v = 2; }")
    val thirdRun = runner.build()

    // then - cache is invalidated and firmware rebuilds
    assertEquals(TaskOutcome.SUCCESS, thirdRun.task(":app:buildFirmware")?.outcome)
  }

  @Test
  fun `flashFirmware skips attachUsbWsl when autoAttach is disabled`() {
    // given
    val runner = createRunner("flashFirmware", "--configuration-cache")
    val expectedPort = PlatformStrategyFactory.detect().defaultPort

    // when
    val result = runner.build()

    // then
    assertEquals(TaskOutcome.SKIPPED, result.task(":attachUsbWsl")?.outcome)
    assertEquals(TaskOutcome.SUCCESS, result.task(":buildFirmware")?.outcome)
    assertEquals(TaskOutcome.SUCCESS, result.task(":flashFirmware")?.outcome)
    assertTrue(result.output.contains("MOCK_IDF_CALLED_WITH: -p $expectedPort -b 921600 flash"))
  }

  private fun createRunner(vararg arguments: String): GradleRunner = GradleRunner.create()
    .withProjectDir(testProjectDir)
    .withPluginClasspath()
    .withEnvironment(customEnv)
    .withArguments(*arguments)

  private fun copyFixture(resourcePath: String, targetFile: File): File {
    val stream = requireNotNull(javaClass.classLoader.getResourceAsStream(resourcePath)) {
      "Missing test resource: $resourcePath"
    }
    targetFile.parentFile?.mkdirs()
    stream.use { input ->
      targetFile.outputStream().use { output -> input.copyTo(output) }
    }
    return targetFile
  }
}
