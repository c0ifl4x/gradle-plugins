package pl.miloszgilga.hostplatform

import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class HostPlatformPluginTest {
  @Test
  fun `plugin registers hostPlatform extension and resolves current platform`() {
    // given
    val project = ProjectBuilder.builder().withName("platform-test").build()

    // when
    project.pluginManager.apply("pl.miloszgilga.gradle.host-platform")

    // then
    val ext = project.extensions.findByType(PlatformExtension::class.java)
    assertNotNull(ext)
    assertEquals(ext.current.os, ext.os)
    assertEquals(ext.current.arch, ext.arch)
    assertTrue(ext.isPlatform(ext.current))
    assertTrue(ext.isOs(ext.os))
    assertTrue(ext.isArch(ext.arch))
  }

  @Test
  fun `OperatingSystem resolves known OS names case-insensitively`() {
    assertEquals(OperatingSystem.MACOS, OperatingSystem.fromName("Mac OS X"))
    assertEquals(OperatingSystem.MACOS, OperatingSystem.fromName("Darwin"))
    assertEquals(OperatingSystem.WINDOWS, OperatingSystem.fromName("Windows 11"))
    assertEquals(OperatingSystem.WINDOWS, OperatingSystem.fromName("Windows Server 2022"))
    assertEquals(OperatingSystem.LINUX, OperatingSystem.fromName("Linux"))
    assertEquals(OperatingSystem.LINUX, OperatingSystem.fromName("FreeBSD Unix"))
    assertEquals(OperatingSystem.UNKNOWN, OperatingSystem.fromName("Solaris"))
    assertEquals(OperatingSystem.UNKNOWN, OperatingSystem.fromName(""))
  }

  @Test
  fun `Architecture resolves known CPU architectures case-insensitively`() {
    assertEquals(Architecture.X86_64, Architecture.fromName("x86_64"))
    assertEquals(Architecture.X86_64, Architecture.fromName("amd64"))
    assertEquals(Architecture.X86_64, Architecture.fromName("X64"))
    assertEquals(Architecture.ARM64, Architecture.fromName("aarch64"))
    assertEquals(Architecture.ARM64, Architecture.fromName("arm64"))
    assertEquals(Architecture.UNKNOWN, Architecture.fromName("i386"))
    assertEquals(Architecture.UNKNOWN, Architecture.fromName(""))
  }

  @Test
  fun `HostPlatform resolves all supported OS and architecture combinations`() {
    assertEquals(HostPlatform.LINUX_X86_64, HostPlatform.resolve("Linux", "amd64"))
    assertEquals(HostPlatform.LINUX_ARM64, HostPlatform.resolve("Linux", "aarch64"))
    assertEquals(HostPlatform.MACOS_X86_64, HostPlatform.resolve("Mac OS X", "x86_64"))
    assertEquals(HostPlatform.MACOS_ARM64, HostPlatform.resolve("Mac OS X", "aarch64"))
    assertEquals(HostPlatform.WINDOWS_X86_64, HostPlatform.resolve("Windows 11", "amd64"))
    assertEquals(HostPlatform.WINDOWS_ARM64, HostPlatform.resolve("Windows 11", "arm64"))

    assertEquals(HostPlatform.UNKNOWN, HostPlatform.resolve("Solaris", "amd64"))
    assertEquals(HostPlatform.UNKNOWN, HostPlatform.resolve("Linux", "riscv64"))
  }

  @Test
  fun `conditional DSL blocks register dependencies only for matching platform`() {
    // given
    val project = ProjectBuilder.builder().build()
    val implConfig = project.configurations.create("implementation")
    project.pluginManager.apply("pl.miloszgilga.gradle.host-platform")
    val ext = project.extensions.getByType(PlatformExtension::class.java)
    val nonMatchingPlatform = HostPlatform.entries.first { it != ext.current && it != HostPlatform.UNKNOWN }

    // when
    ext.on(ext.current) {
      add("implementation", "com.example:matched-platform:1.0.0")
    }
    ext.on(nonMatchingPlatform) {
      add("implementation", "com.example:unmatched-platform:1.0.0")
    }
    ext.onOs(ext.os) {
      add("implementation", "com.example:matched-os:1.0.0")
    }
    ext.onArch(ext.arch) {
      add("implementation", "com.example:matched-arch:1.0.0")
    }

    // then
    val registeredNames = implConfig.dependencies.map { it.name }
    assertTrue("matched-platform" in registeredNames)
    assertTrue("matched-os" in registeredNames)
    assertTrue("matched-arch" in registeredNames)
    assertFalse("unmatched-platform" in registeredNames)
  }
}
