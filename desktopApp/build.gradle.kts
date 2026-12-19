plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    // Reuse the existing JVM music-provider clients without pulling in Android UI/services.
    implementation(projects.providers.innertube)
    implementation(projects.providers.lrclib)
}

compose.desktop {
    application {
        mainClass = "app.vitune.desktop.MainKt"

        nativeDistributions {
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe
            )
            packageName = "MUSIZZZ"
            packageVersion = "1.0.0"
            description = "MUSIZZZ Desktop music player"
            vendor = "MUSIZZZ"
        }
    }
}
