package pl.miloszgilga.hostplatform

/**
 * Supported host operating system families detected from the JVM `os.name` system property.
 *
 * @author Miłosz Gilga
 * @since 1.0.0
 */
enum class OperatingSystem {
  /**
   * Linux and Unix-like distributions.
   *
   * @since 1.0.0
   */
  LINUX,

  /**
   * Apple macOS / Darwin operating systems.
   *
   * @since 1.0.0
   */
  MACOS,

  /**
   * Microsoft Windows operating systems.
   *
   * @since 1.0.0
   */
  WINDOWS,

  /**
   * Fallback value when the operating system cannot be matched to a known family.
   *
   * @since 1.0.0
   */
  UNKNOWN,
  ;

  companion object {
    /**
     * Resolves an [OperatingSystem] from a raw `os.name` system property string.
     *
     * Matching is case-insensitive:
     * - `"mac"` or `"darwin"` -> [MACOS]
     * - `"win"` -> [WINDOWS]
     * - `"nux"` or `"nix"` -> [LINUX]
     * - any other value -> [UNKNOWN]
     *
     * @param raw Raw operating system name (typically from `System.getProperty("os.name")`).
     * @return Matched [OperatingSystem] constant, or [UNKNOWN] if unrecognized.
     * @since 1.0.0
     */
    internal fun fromName(raw: String): OperatingSystem {
      val normalized = raw.lowercase()
      return when {
        "mac" in normalized || "darwin" in normalized -> MACOS
        "win" in normalized -> WINDOWS
        "nux" in normalized || "nix" in normalized -> LINUX
        else -> UNKNOWN
      }
    }
  }
}

/**
 * Supported CPU architectures detected from the JVM `os.arch` system property.
 *
 * @author Miłosz Gilga
 * @since 1.0.0
 */
enum class Architecture {
  /**
   * 64-bit x86 architecture (`x86_64`, `amd64`, `x64`).
   *
   * @since 1.0.0
   */
  X86_64,

  /**
   * 64-bit ARM architecture (`aarch64`, `arm64`), including Apple Silicon and ARM servers.
   *
   * @since 1.0.0
   */
  ARM64,

  /**
   * Fallback value when the CPU architecture cannot be matched to a known type.
   *
   * @since 1.0.0
   */
  UNKNOWN,
  ;

  companion object {
    /**
     * Resolves an [Architecture] from a raw `os.arch` system property string.
     *
     * Matching is case-insensitive:
     * - `"x86_64"`, `"amd64"`, `"x64"` -> [X86_64]
     * - `"aarch64"`, `"arm64"` -> [ARM64]
     * - any other value -> [UNKNOWN]
     *
     * @param raw Raw architecture identifier (typically from `System.getProperty("os.arch")`).
     * @return Matched [Architecture] constant, or [UNKNOWN] if unrecognized.
     * @since 1.0.0
     */
    internal fun fromName(raw: String): Architecture = when (raw.lowercase()) {
      "x86_64", "amd64", "x64" -> X86_64
      "aarch64", "arm64" -> ARM64
      else -> UNKNOWN
    }
  }
}

/**
 * Combined host platform descriptor pairing an [OperatingSystem] with a CPU [Architecture] and its standard
 * Maven/Gradle native artifact [classifier].
 *
 * @property os Operating system family of this platform.
 * @property arch CPU architecture of this platform.
 * @property classifier Standard native artifact classifier (for example `"linux_amd64"`, `"macos_arm64"`).
 * @author Miłosz Gilga
 * @since 1.0.0
 */
enum class HostPlatform(
  val os: OperatingSystem,
  val arch: Architecture,
  val classifier: String,
) {
  /**
   * Linux on 64-bit x86 (`linux_amd64`).
   *
   * @since 1.0.0
   */
  LINUX_X86_64(OperatingSystem.LINUX, Architecture.X86_64, "linux_amd64"),

  /**
   * Linux on 64-bit ARM (`linux_arm64`).
   *
   * @since 1.0.0
   */
  LINUX_ARM64(OperatingSystem.LINUX, Architecture.ARM64, "linux_arm64"),

  /**
   * macOS on 64-bit Intel x86 (`macos_amd64`).
   *
   * @since 1.0.0
   */
  MACOS_X86_64(OperatingSystem.MACOS, Architecture.X86_64, "macos_amd64"),

  /**
   * macOS on 64-bit Apple Silicon ARM (`macos_arm64`).
   *
   * @since 1.0.0
   */
  MACOS_ARM64(OperatingSystem.MACOS, Architecture.ARM64, "macos_arm64"),

  /**
   * Windows on 64-bit x86 (`windows_amd64`).
   *
   * @since 1.0.0
   */
  WINDOWS_X86_64(OperatingSystem.WINDOWS, Architecture.X86_64, "windows_amd64"),

  /**
   * Windows on 64-bit ARM (`windows_arm64`).
   *
   * @since 1.0.0
   */
  WINDOWS_ARM64(OperatingSystem.WINDOWS, Architecture.ARM64, "windows_arm64"),

  /**
   * Fallback platform when either the operating system or architecture is [OperatingSystem.UNKNOWN] /
   * [Architecture.UNKNOWN].
   *
   * @since 1.0.0
   */
  UNKNOWN(OperatingSystem.UNKNOWN, Architecture.UNKNOWN, "unknown");

  companion object {
    /**
     * Resolves a [HostPlatform] by matching raw `os.name` and `os.arch` strings against known combinations.
     *
     * @param osName Raw operating system name.
     * @param osArch Raw CPU architecture name.
     * @return Matching [HostPlatform] entry, or [UNKNOWN] if no combination matches.
     * @since 1.0.0
     */
    internal fun resolve(osName: String, osArch: String): HostPlatform {
      val os = OperatingSystem.fromName(osName)
      val arch = Architecture.fromName(osArch)
      return entries.firstOrNull { it.os == os && it.arch == arch } ?: UNKNOWN
    }
  }
}
