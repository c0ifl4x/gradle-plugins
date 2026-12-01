version = "1.0.0"

gradlePlugin {
  website.set("https://github.com/c0ifl4x/gradle-plugins")
  vcsUrl.set("https://github.com/c0ifl4x/gradle-plugins.git")

  plugins {
    create("hostPlatform") {
      id = "pl.miloszgilga.gradle.host-platform"
      implementationClass = "pl.miloszgilga.hostplatform.HostPlatformPlugin"
      displayName = "Host Platform Plugin"
      description = "Detects current host OS and architecture and provides conditional dependency DSL"
      tags.set(listOf("platform", "os", "architecture", "native", "dependencies"))
    }
  }
}

publishing {
  publications.withType<MavenPublication>().configureEach {
    pom {
      name.set("Host Platform Gradle Plugin")
      description.set("Gradle plugin for detecting host operating system and architecture with conditional dependency declarations.")
    }
  }
}
