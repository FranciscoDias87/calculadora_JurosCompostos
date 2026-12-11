import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
  id("org.jetbrains.kotlin.multiplatform")
}

val enableIosTargets = providers.gradleProperty("enableIosTargets")
  .map { it.toBoolean() }
  .getOrElse(false)

kotlin {
  jvm {
    compilerOptions {
      jvmTarget.set(JvmTarget.JVM_11)
    }
  }

  if (enableIosTargets) {
    val xcf = XCFramework("SimulaJurosShared")
    listOf(
      iosArm64(),
      iosSimulatorArm64()
    ).forEach { iosTarget ->
      iosTarget.binaries.framework {
        baseName = "SimulaJurosShared"
        isStatic = true
        xcf.add(this)
      }
    }
  }

  sourceSets {
    commonMain.dependencies {
      // Pure Kotlin stdlib only so :shared builds cleanly offline and exports cleanly to SwiftUI/iOS.
    }
    commonTest.dependencies {
      implementation(kotlin("test"))
    }
    jvmTest.dependencies {
      implementation(libs.junit)
    }
  }
}
