import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    // Must match :shared's toolchain: Filament's desktop backend needs JDK 22+ at compile and run time.
    jvmToolchain(25)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.experimental.MainKt"
        // Run (and package) with the JDK 25 toolchain instead of the JDK Gradle itself runs on.
        javaHome = javaToolchains.launcherFor {
            languageVersion = JavaLanguageVersion.of(25)
        }.get().metadata.installationPath.asFile.absolutePath
        // Filament calls native code through FFM; allow it without a restricted-method warning.
        jvmArgs += "--enable-native-access=ALL-UNNAMED"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Exe)
            // Matches Android APK naming (robot3d-{version}); Exe/Msi requires MAJOR.MINOR.BUILD.
            packageName = "robot3d"
            packageVersion = "1.0.0"

            windows {
                iconFile = project.file("icons/app_icon.ico")
            }
            macOS {
                iconFile = project.file("icons/app_icon.icns")
            }
            linux {
                iconFile = project.file("icons/app_icon.png")
            }
        }
    }
}