package pl.miloszgilga.hostplatform

import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Gradle plugin that detects the current host operating system and CPU architecture and registers the
 * `hostPlatform` DSL extension (`hostPlatform { ... }`).
 *
 * @author Miłosz Gilga
 * @since 1.0.0
 */
class HostPlatformPlugin : Plugin<Project> {
  override fun apply(project: Project) {
    project.extensions.create("hostPlatform", PlatformExtension::class.java)
  }
}
