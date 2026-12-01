package pl.miloszgilga.hostplatform

import org.gradle.api.artifacts.dsl.DependencyHandler
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import javax.inject.Inject

/**
 * Configuration and query extension for the Host Platform Gradle plugin (`hostPlatform { ... }`).
 *
 * Exposes the resolved [HostPlatform], [OperatingSystem], and [Architecture] in a configuration-cache-safe manner
 * and provides declarative DSL blocks for registering platform-specific dependencies.
 *
 * @author Miłosz Gilga
 * @since 1.0.0
 */
abstract class PlatformExtension @Inject constructor(
  providers: ProviderFactory,
  private val dependencies: DependencyHandler,
) {
  /**
   * Detected [HostPlatform] combining the host operating system and CPU architecture.
   *
   * @since 1.0.0
   */
  val current: HostPlatform = HostPlatform.resolve(
    osName = providers.propertyWithSystemFallback("hostPlatform.osName", "os.name").get(),
    osArch = providers.propertyWithSystemFallback("hostPlatform.osArch", "os.arch").get(),
  )

  /**
   * Detected [OperatingSystem] family of the current host.
   *
   * @since 1.0.0
   */
  val os: OperatingSystem get() = current.os

  /**
   * Detected CPU [Architecture] of the current host.
   *
   * @since 1.0.0
   */
  val arch: Architecture get() = current.arch

  /**
   * Checks whether [current] matches any of the given [platforms].
   *
   * @param platforms Candidate [HostPlatform] values to test against.
   * @return `true` if [current] is contained in [platforms], `false` otherwise.
   * @since 1.0.0
   */
  fun isPlatform(vararg platforms: HostPlatform): Boolean = current in platforms

  /**
   * Checks whether [os] matches any of the given [systems].
   *
   * @param systems Candidate [OperatingSystem] values to test against.
   * @return `true` if [os] is contained in [systems], `false` otherwise.
   * @since 1.0.0
   */
  fun isOs(vararg systems: OperatingSystem): Boolean = os in systems

  /**
   * Checks whether [arch] matches any of the given [architectures].
   *
   * @param architectures Candidate [Architecture] values to test against.
   * @return `true` if [arch] is contained in [architectures], `false` otherwise.
   * @since 1.0.0
   */
  fun isArch(vararg architectures: Architecture): Boolean = arch in architectures

  /**
   * Executes the dependency configuration [block] if [current] matches any of the specified [platforms].
   *
   * @param platforms Target [HostPlatform] values for which dependencies should be registered.
   * @param block Configuration lambda executed with the project's [DependencyHandler] as receiver.
   * @since 1.0.0
   */
  fun on(vararg platforms: HostPlatform, block: DependencyHandler.() -> Unit) {
    if (current in platforms) {
      dependencies.block()
    }
  }

  /**
   * Executes the dependency configuration [block] if [os] matches any of the specified [systems].
   *
   * @param systems Target [OperatingSystem] families for which dependencies should be registered.
   * @param block Configuration lambda executed with the project's [DependencyHandler] as receiver.
   * @since 1.0.0
   */
  fun onOs(vararg systems: OperatingSystem, block: DependencyHandler.() -> Unit) {
    if (os in systems) {
      dependencies.block()
    }
  }

  /**
   * Executes the dependency configuration [block] if [arch] matches any of the specified [architectures].
   *
   * @param architectures Target CPU [Architecture] types for which dependencies should be registered.
   * @param block Configuration lambda executed with the project's [DependencyHandler] as receiver.
   * @since 1.0.0
   */
  fun onArch(vararg architectures: Architecture, block: DependencyHandler.() -> Unit) {
    if (arch in architectures) {
      dependencies.block()
    }
  }
}

private fun ProviderFactory.propertyWithSystemFallback(
  gradlePropertyName: String,
  systemPropertyName: String,
): Provider<String> = gradleProperty(gradlePropertyName)
  .orElse(systemProperty(systemPropertyName))
  .orElse("")
